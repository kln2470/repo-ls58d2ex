# AdventurePrefix

一款 Minecraft Paper 自定义前缀插件：自研文本引擎（`&` / 十六进制 / RGB / 渐变）、PAPI 变量输出、基于权限的组前缀，以及付费时限自定义前缀（含事后审核 GUI）。

- 目标游戏版本：Minecraft 1.21.x
- 构建：Gradle 9.1.0 + JDK 25（Paper API `1.21.8-R0.1-SNAPSHOT`）
- 展示方式：**仅通过 PAPI 变量输出**，不接管聊天 / Tab / nametag

## 功能

### 文本引擎（默认自研 `native`，可切 `minimessage` 备用）
- 传统颜色码：`&aHello &c&lWorld`
- 十六进制：`&#FF8800文字` 或 `#FF8800文字`
- 自定义 RGB：`&{255,136,0}文字`
- 渐变（逐字素线性插值）：`<gradient:#FF0000:#00FF00>ABCDE</gradient>`，支持多锚点 `<gradient:#FF0000:#FFFF00:#00FF00>...`

### 前缀系统
- 组前缀：权限节点 + 权重优先级（`prefixes.yml`）
- 管理员个人覆盖前缀
- 全程热加载（`/aprefix reload`，改定义即时生效）

### 付费时限自定义前缀
- 4 套方案：个人/组团 × 季度(P3M)/年度(P1Y)，人数、价格、期限全部可配
- 一次性资格：不使用不消耗；激活（首次设置）起算期限；到期回退默认
- 重购折扣（默认半价 `0.5`，仅对更改重购）、可配更改次数（默认锁定）
- 字符校验：按 Unicode 字素簇计数（颜色/格式标记不计），1~12 可配，过滤换行/零宽/首尾空格/脏词
- **提交即生效 + 事后审核**：管理员在箱子 GUI（`/aprefix admin log`）中左键通过、右键驳回（输入理由回车生效），多管理员同步处理

### 存储（`StorageProvider` 统一接口）
- `yaml`（默认）/ `sqlite` / `mysql`
- 原样存纯文本模板（UTF-8 全保真，不在存储层解析颜色）
- 全程参数化预编译语句防注入；MySQL 用 `utf8mb4` + HikariCP 连接池

### PAPI 变量
`%adventureprefix_prefix%`、`_prefix_mini%`、`_prefix_plain%`、`_prefix_raw%`、`_eligible%`、`_plan%`、`_remaining_days%`

## 指令

| 指令 | 权限 | 功能 |
|---|---|---|
| `/aprefix help` | use | 帮助 |
| `/aprefix custom <内容>` | use | 设置自定义前缀（需资格） |
| `/aprefix custom clear` | use | 清除自定义前缀 |
| `/aprefix status [玩家]` | use | 查看资格与到期 |
| `/aprefix team add\|remove\|list <玩家>` | use | 团队成员管理 |
| `/aprefix preview <内容>` | use | 预览渲染 |
| `/aprefix version` | use | 版本信息 |
| `/aprefix reload` | admin | 热重载配置/前缀/存储 |
| `/aprefix list` | admin | 列出组前缀定义 |
| `/aprefix engine <native\|minimessage>` | admin | 切换文本引擎 |
| `/aprefix grant <玩家> <方案> [renew]` | admin | 授予/续费资格 |
| `/aprefix revoke <玩家>` | admin | 撤销资格 |
| `/aprefix set <玩家> <内容>` | admin | 管理员设置玩家前缀 |
| `/aprefix clear <玩家>` | admin | 管理员清除玩家前缀 |
| `/aprefix admin log` | admin | 打开审核 GUI |

根命令别名：`/apre`、`/ap`。

## 配置文件
- `config.yml`：引擎、计数规则、定价、方案 1~4、存储后端、审核扫描间隔
- `prefixes.yml`：组前缀定义（权重 / 权限 / 模板）
- `messages.yml`：所有玩家可见文案（支持颜色标记 + PAPI）
- `sounds.yml`：逐事件音效（可配可开关）

> 所有对玩家的提示、提醒、消息、音效、价格、组团人数等均为非硬编码。

## 构建

```bash
./gradlew build
```

产物：`build/libs/AdventurePrefix-0.1.0.jar`（FAT jar，已内置 HikariCP / SQLite / MySQL 驱动）。

## 支付对接（AdventurePay）

对外提供 `AdventurePrefixApi`（`grant` / `revoke` / `isEligible` / `price` 等）与 `PrefixGrantEvent`，并可通过控制台命令 `aprefix grant <player> <plan> [renew]` 授予资格。与 AdventurePay 的最终对接细节待通读其源码后定稿。
