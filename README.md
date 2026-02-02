## PSCX - Passive Scan Client X

**作者**: youmulijiang

**English README**: [README_EN.md](README_EN.md)

PSCX 是一个 Burp Suite 扩展插件（基于 Montoya API），用于将 Burp 中捕获/产生的 HTTP 流量镜像转发到一个或多个下游“代理式扫描器”。

---

## 1) 插件作用

- 从 Burp 中拦截 HTTP 请求（通过 HTTP Handler）。
- 先进行过滤与去重判断。
- 将符合条件的请求异步转发到你配置的代理服务器（下游扫描器）。
- 便于把 Burp 的流量接入多个被动/辅助扫描链路，无需手动导出请求。

---

## 2) 主要特性

- 多标签配置：每个标签对应一个独立的转发配置与规则。
- 每个标签独立启停转发。
- 右键菜单：支持对选中请求执行 "Send to PSCX" 并选择目标标签。
- 过滤（黑名单）：域名黑名单 + 路径后缀黑名单。
- 多种去重策略：NONE / HASH / PARAM / SMART / AUTH。

---

## 3) 去重策略说明

- **NONE**
  - 不去重，所有请求都会被转发。

- **HASH**
  - 完全去重，按 `method + 完整 url + body hash` 精确匹配。

- **PARAM**
  - 忽略无参请求；主要按 URL 路径 + 参数名结构去重。

- **SMART**
  - 智能去重；参数结构相同即视为重复。
  - 支持 JSON 请求体与 URL 编码 JSON 的嵌套解析。

- **AUTH**
  - 认证去重；将 Cookie/Token 等认证信息纳入去重键。
  - 适合多用户/多会话场景（不同认证信息可作为不同请求转发）。

---

## 4) 安装

### 从源码构建

1. 确保 Burp Suite 支持 Montoya API（建议使用 Java 17 运行环境）。
2. 使用 Maven 构建 jar：`mvn clean package`
3. 构建产物通常在 `target/` 下（例如 `target/PSCX-1.0-SNAPSHOT.jar`）。

### 加载到 Burp

- Burp Suite -> Extensions -> Installed -> Add -> 类型选择 Java -> 选择构建出的 jar。

---

## 5) 使用方法

1. 在 Burp 中打开 "PSCX" 标签页。
2. 新建/配置标签：代理地址（host/port）、超时、间隔、可选认证信息。
3. 按需配置过滤规则（域名黑名单、后缀黑名单）。
4. 选择去重策略。
5. 启用该标签的转发开关开始镜像。
6. 可选：在任意请求列表中右键 -> "Send to PSCX" -> 选择目标标签。

---

## 6) 注意事项

- 插件会将请求转发到你配置的代理目标，开启前请确认数据合规与敏感信息处理。
- 若下游扫描器/代理对某些流量不友好，可通过过滤与去重降低噪音与误报。

