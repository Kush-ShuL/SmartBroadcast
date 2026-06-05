package top.mc_plfd_host.smartBroadcast.expression;

import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public final class ExpressionEvaluator {
    private final JavaPlugin plugin;

    public ExpressionEvaluator(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean evaluate(String expression, ExpressionContext context) {
        try {
            return new Parser(tokenize(expression), context).parse();
        } catch (RuntimeException exception) {
            plugin.getLogger().warning("Invalid expression '" + expression + "': " + exception.getMessage());
            return false;
        }
    }

    private List<String> tokenize(String expression) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        char quote = '\0';
        for (int index = 0; index < expression.length(); index++) {
            char character = expression.charAt(index);
            if (quoted) {
                current.append(character);
                if (character == quote) {
                    tokens.add(current.toString());
                    current.setLength(0);
                    quoted = false;
                }
                continue;
            }
            if (character == '\'' || character == '"') {
                flush(tokens, current);
                quoted = true;
                quote = character;
                current.append(character);
                continue;
            }
            if (Character.isWhitespace(character)) {
                flush(tokens, current);
                continue;
            }
            if (index + 1 < expression.length()) {
                String two = expression.substring(index, index + 2);
                if (two.equals("&&") || two.equals("||") || two.equals("==") || two.equals("!=") || two.equals(">=") || two.equals("<=")) {
                    flush(tokens, current);
                    tokens.add(two);
                    index++;
                    continue;
                }
            }
            if (character == '(' || character == ')' || character == '!' || character == '>' || character == '<') {
                flush(tokens, current);
                tokens.add(String.valueOf(character));
                continue;
            }
            current.append(character);
        }
        flush(tokens, current);
        return tokens;
    }

    private void flush(List<String> tokens, StringBuilder current) {
        if (!current.isEmpty()) {
            tokens.add(current.toString());
            current.setLength(0);
        }
    }

    private static final class Parser {
        private final List<String> tokens;
        private final ExpressionContext context;
        private int position;

        private Parser(List<String> tokens, ExpressionContext context) {
            this.tokens = tokens;
            this.context = context;
        }

        private boolean parse() {
            boolean value = parseOr();
            if (position != tokens.size()) {
                throw new IllegalArgumentException("Unexpected token: " + peek());
            }
            return value;
        }

        private boolean parseOr() {
            boolean value = parseAnd();
            while (match("||")) {
                value = value || parseAnd();
            }
            return value;
        }

        private boolean parseAnd() {
            boolean value = parseNot();
            while (match("&&")) {
                value = value && parseNot();
            }
            return value;
        }

        private boolean parseNot() {
            if (match("!")) {
                return !parseNot();
            }
            if (match("(")) {
                boolean value = parseOr();
                expect(")");
                return value;
            }
            return parseComparison();
        }

        private boolean parseComparison() {
            Object left = parseValue();
            if (position >= tokens.size() || tokens.get(position).equals(")") || tokens.get(position).equals("&&") || tokens.get(position).equals("||")) {
                return truthy(left);
            }
            String operator = tokens.get(position++);
            Object right = parseValue();
            return compare(left, operator, right);
        }

        private Object parseValue() {
            String token = next();
            if (token.equalsIgnoreCase("true") || token.equalsIgnoreCase("false")) {
                return Boolean.parseBoolean(token);
            }
            if ((token.startsWith("\'") && token.endsWith("\'")) || (token.startsWith("\"") && token.endsWith("\""))) {
                return token.substring(1, token.length() - 1);
            }
            if (token.startsWith("%") && token.endsWith("%")) {
                return context.resolve(token);
            }
            try {
                return Double.parseDouble(token);
            } catch (NumberFormatException ignored) {
                return context.resolve(token);
            }
        }

        private boolean compare(Object left, String operator, Object right) {
            if (operator.equals("contains")) {
                return String.valueOf(left).contains(String.valueOf(right));
            }
            if (operator.equals("matches")) {
                return String.valueOf(left).matches(String.valueOf(right));
            }
            if (operator.equals("==")) {
                return String.valueOf(left).equalsIgnoreCase(String.valueOf(right));
            }
            if (operator.equals("!=")) {
                return !String.valueOf(left).equalsIgnoreCase(String.valueOf(right));
            }
            double leftNumber = number(left);
            double rightNumber = number(right);
            return switch (operator) {
                case ">" -> leftNumber > rightNumber;
                case ">=" -> leftNumber >= rightNumber;
                case "<" -> leftNumber < rightNumber;
                case "<=" -> leftNumber <= rightNumber;
                default -> throw new IllegalArgumentException("Unknown operator: " + operator);
            };
        }

        private double number(Object value) {
            if (value instanceof Number number) {
                return number.doubleValue();
            }
            return Double.parseDouble(String.valueOf(value));
        }

        private boolean truthy(Object value) {
            if (value instanceof Boolean bool) {
                return bool;
            }
            if (value instanceof Number number) {
                return number.doubleValue() != 0.0D;
            }
            return !String.valueOf(value).isBlank();
        }

        private boolean match(String token) {
            if (position < tokens.size() && tokens.get(position).equals(token)) {
                position++;
                return true;
            }
            return false;
        }

        private void expect(String token) {
            if (!match(token)) {
                throw new IllegalArgumentException("Expected " + token + ", got " + peek());
            }
        }

        private String next() {
            if (position >= tokens.size()) {
                throw new IllegalArgumentException("Unexpected end of expression");
            }
            return tokens.get(position++);
        }

        private String peek() {
            return position >= tokens.size() ? "<end>" : tokens.get(position);
        }
    }
}
