# SmartBroadcast

[English](README.md)

SmartBroadcast 是一个面向 Paper / Folia 1.20.1 的智能 Minecraft 局域网发现协议广播插件。它可以根据表达式规则决定什么时候向 Minecraft 客户端广播 LAN 服务器信息，以及广播什么 MOTD。

## 功能特性

- 支持 Folia：使用 `GlobalRegionScheduler` 和 `AsyncScheduler`，`plugin.yml` 已声明 `folia-supported: true`
- 支持 Minecraft 局域网发现协议：向 `224.0.2.60:4445` 发送 UDP 多播包
- 支持多个规则：按配置顺序匹配，第一条表达式为 true 的规则生效
- 支持“不广播”规则：匹配规则后可通过 `broadcast: false` 阻止广播
- 支持表达式判断：玩家数、白名单、端口、MOTD、PlaceholderAPI 占位符等
- 支持 PlaceholderAPI：表达式和 MOTD 内容均可使用 PAPI 占位符
- 支持 MiniMessage：自定义 MOTD 可写 MiniMessage，插件会转换为 legacy 文本
- 支持服务器当前 MOTD：使用 `{server_motd}` 广播 Paper 当前 MOTD
- 支持热重载：`/smartbroadcast reload`

## 局域网发现协议

Minecraft 客户端在服务器列表界面会监听 `224.0.2.60:4445` 的 UDP 多播数据包。服务端需要发送 UTF-8 字符串：

```text
[MOTD]<服务端MOTD>[/MOTD][AD]<服务端端口>[/AD]
```

注意：该协议不支持 Adventure 富文本组件。SmartBroadcast 会将 MiniMessage 或服务器 MOTD 转换成 legacy `§` 文本后再广播，以便客户端正确解析。

## 默认行为

默认配置只在服务器有玩家在线时广播当前服务器 MOTD：

```yaml
rules:
  - name: "players-online"
    expression: "online > 0"
    broadcast: true
    motd: "{server_motd}"
```

如果没有规则匹配，则不会发送局域网广播。

## 安装

1. 构建插件:

```bash
./gradlew shadowJar
```

2. 将生成的插件放入服务端 `plugins` 目录：

```text
build/libs/SmartBroadcast-1.0.0.jar
```

3. 启动 Paper / Folia 1.20.1 服务端。
4. 如需 PlaceholderAPI 支持，请同时安装 PlaceholderAPI。

## 命令与权限

| 命令 | 权限 | 说明 |
| --- | --- | --- |
| `/smartbroadcast reload` | `smartbroadcast.admin` | 重载配置 |
| `/sbc reload` | `smartbroadcast.admin` | 重载配置 |
| `/lanbroadcast reload` | `smartbroadcast.admin` | 重载配置 |

## 配置说明

```yaml
broadcast:
  enabled: true
  address: "224.0.2.60"
  port: 4445
  interval-millis: 1500
  advertised-port: -1
```

- `enabled`：是否启用广播
- `address`：LAN 发现协议多播地址，默认 `224.0.2.60`
- `port`：LAN 发现协议多播端口，默认 `4445`
- `interval-millis`：广播间隔，原版约为 1500ms
- `advertised-port`：广播给客户端的服务器端口，`-1` 表示使用当前服务端端口

## 表达式规则

规则按顺序检查，第一条表达式为 true 的规则会被使用。

### 布尔运算

```text
&&  与
||  或
!   非
```

示例：

```yaml
expression: "online > 0 && !whitelist"
```

### 括号

```yaml
expression: "(online > 0 && !whitelist) || %server_tps_1% >= 18"
```

### 比较运算

```text
==  等于
!=  不等于
>   大于
>=  大于等于
<   小于
<=  小于等于
```

### 字符串运算

```text
contains  包含
matches   正则匹配
```

示例：

```yaml
expression: "motd contains 'Survival'"
expression: "%server_name% matches 'Lobby.*'"
```

### 字面量

支持：

- `true`
- `false`
- 数字，例如 `0`、`18.5`
- 字符串，例如 `'Lobby'` 或 `"Survival"`

### 内置变量

| 变量 | 类型 | 说明 |
| --- | --- | --- |
| `online` | 数字 | 当前在线玩家数 |
| `max_players` | 数字 | 最大玩家数 |
| `port` | 数字 | 广播给客户端的端口 |
| `whitelist` | 布尔 | 白名单是否开启 |
| `motd` | 字符串 | 当前服务端 MOTD 的纯文本形式 |

### PlaceholderAPI

安装 PlaceholderAPI 后，可以直接在表达式和 MOTD 中使用 PAPI 占位符：

```yaml
expression: "%server_online% > 0"
expression: "%server_tps_1% >= 18"
expression: "%server_name% contains 'Lobby'"

motd: "<green>%server_online%</green><gray>/</gray><yellow>%server_max_players%</yellow>"
```

## MOTD 渲染

### 广播当前服务端 MOTD

```yaml
motd: "{server_motd}"
```

插件会读取 Paper 当前 MOTD，并转换为 legacy 文本广播。

### 自定义 MiniMessage MOTD

```yaml
motd: "<gradient:#55ff55:#00aaaa>SmartBroadcast</gradient> <gray>|</gray> <yellow>%server_online%</yellow>"
```

插件处理流程：

1. 应用 PlaceholderAPI
2. 解析 MiniMessage
3. 转换为 legacy `§` 文本
4. 按 LAN 协议发送 UDP 多播包

## 多规则示例

```yaml
rules:
  - name: "hide-when-whitelist"
    expression: "whitelist == true"
    broadcast: false

  - name: "good-tps"
    expression: "online > 0 && %server_tps_1% >= 18"
    broadcast: true
    motd: "{server_motd}"

  - name: "fallback"
    expression: "online > 0"
    broadcast: true
    motd: "<yellow>Server is online</yellow>"
```

## 构建要求

- Java 17+
- Gradle
- Paper API 1.20.1

构建命令：

```bash
./gradlew shadowJar
```

如果本地没有 Gradle Wrapper，可使用已安装的 Gradle：

```bash
gradle shadowJar
```

## 测试建议

- 在 Folia 1.20.1 上启动插件，确认控制台无报错
- 执行 `/smartbroadcast reload` 测试热重载
- 有玩家在线时，在同一局域网客户端刷新服务器列表
- 测试 `broadcast: false` 是否能阻止广播
- 安装 PlaceholderAPI 后测试 `%server_online%`、`%server_tps_1%` 等表达式

## 许可证

本项目基于 GNU 通用公共许可证 v3.0 发布，详见 [LICENSE](LICENSE)。
