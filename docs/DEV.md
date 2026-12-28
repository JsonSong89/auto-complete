# 构建与发布（维护者）

[English](DEV.en.md) · [用户指南](GUIDE.md) · [贡献](../CONTRIBUTING.zh.md)

用户安装请走 [Marketplace](https://plugins.jetbrains.com/plugin/33040-auto-complete) 或 GitHub Release，不必读本页。

## 环境

| 目标 | 要求 |
|---|---|
| JetBrains 插件 | **JDK 21**（勿用 Homebrew 默认 openjdk 26；字节码目标 Java 21） |
| 签名 / CI 分发 | Secrets：`CERTIFICATE_CHAIN`、`PRIVATE_KEY`（可选 `PRIVATE_KEY_PASSWORD`、`PUBLISH_TOKEN`） |

```bash
# macOS 示例
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
```

## 测试与本地打包

```bash
./gradlew :core:test :plugin:test
./gradlew :plugin:verifyPlugin
./scripts/package-local.sh
```

- `scripts/package-local.sh` 在构建 JetBrains ZIP 后会自动校验包完整性（确认非占位 `<change-notes>`、且**不含** `kotlin-stdlib*.jar` 与 `annotations-*.jar`）。

| 产物 | 路径 |
|---|---|
| JetBrains ZIP | `apps/jetbrains/plugin/build/distributions/`（有签名 env 时为 `*-signed.zip`） |

沙箱：`./gradlew :plugin:runIde`。`package-local.sh` 只跑 `:core:test` 与 ZIP 完整性校验，完整验证请执行上面的全部命令。

## IntelliJ IDEA 2024.2–2026.2+ 兼容策略

- **单包基线与字节码**：保持 `pluginSinceBuild=242`、不设上限 `untilBuild`（`null`），使用 **JDK 21** 编译（classfile 65）。
- **纯 Swing UI**：设置页为标准 `applicationConfigurable`（Swing），日志为 Swing 工具窗口；不依赖 JCEF / 内嵌浏览器。
- **零 `kotlin-stdlib` / `annotations` 打包**：`:plugin` 依赖 `:core` 时显式排除 `org.jetbrains.kotlin` 与 `org.jetbrains:annotations`，避免与 IDEA 2025/2026 内置 Kotlin 运行时发生 `LinkageError`；CI 与 `scripts/package-local.sh` 均强制拦截违规 JAR。
- **二进制稳定 API**：Inline Completion 与动作调用显式传全参/显式实现（消除 Kotlin `$default` 与 `DefaultConstructorMarker` 脆弱签名），使用公开 `ShowSettingsUtil` 按稳定 Configurable ID 打开设置/Keymap，不在热路径或 EDT 阻塞 `PasswordSafe`。
- **CI 兼容矩阵门禁**：`verify-plugin` Job 在每次 PR、main 推送、发布 tag 及每周定时任务中运行 `./gradlew :plugin:verifyPlugin`（验证推荐 IDE 矩阵）。

## 签名与 Marketplace

插件页：https://plugins.jetbrains.com/plugin/33040-auto-complete · 数字 ID `33040` · 代码 id `io.autocomplete`

```bash
# 仓库外生成材料示例
mkdir -p ~/.jb-plugin-signing && cd ~/.jb-plugin-signing
openssl genrsa -out private.pem 4096
openssl req -new -x509 -key private.pem -out chain.crt -days 3650

export CERTIFICATE_CHAIN="$(cat ~/.jb-plugin-signing/chain.crt)"
export PRIVATE_KEY="$(cat ~/.jb-plugin-signing/private.pem)"
./gradlew :plugin:buildPlugin :plugin:signPlugin
# → apps/jetbrains/plugin/build/distributions/auto-complete-*-signed.zip
```

| Secret | 用途 |
|---|---|
| `CERTIFICATE_CHAIN` / `PRIVATE_KEY` | 签名（CI 有则只上传 signed ZIP） |
| `PRIVATE_KEY_PASSWORD` | 可选 |
| `PUBLISH_TOKEN` | 可选 `publishPlugin` |

官网嵌入卡片（GitHub README **不能**跑脚本，请用 badge）：

```html
<script src="https://plugins.jetbrains.com/assets/scripts/mp-widget.js"></script>
<script>
  MarketplaceWidget.setupMarketplaceWidget('card', 33040, "#yourelement");
</script>
```

官方：[Plugin Signing](https://plugins.jetbrains.com/docs/intellij/plugin-signing.html) · [Publishing](https://plugins.jetbrains.com/docs/intellij/publishing-plugin.html)

## CI 与发版

| 场景 | 行为 |
|---|---|
| PR / main push | `jvm`（测试 + 未签名 ZIP 完整性门禁，不上传分发产物）、`verify-plugin`（`:plugin:verifyPlugin`） |
| 每周定时 (`schedule`) | 自动运行上述测试与 `:plugin:verifyPlugin`，持续监控新版 IDEA / EAP 兼容性 |
| 指向 `main` 历史的注释 `v*` tag | 等待 `jvm` 与 `verify-plugin` 通过后执行 `buildPlugin` + `signPlugin` + 签名 ZIP 完整性校验，仅上传 `*-signed.zip` 并创建 GitHub Release |
| 合格 `v*` tag + `PUBLISH_TOKEN` | 可选 Marketplace API 发布（相同 ZIP 完整性校验通过后执行 `publishPlugin`） |
| 侧分支、轻量或未合入 main 的 `v*` tag | CI 失败；不打包、不创建 Release、不发布 Marketplace |

清单：对齐 `package.json`、`gradle.properties`、`CHANGELOG.md` 版本号 → 更新 `CHANGELOG.md` → 完整测试 → 将 release commit 合入并验证 `main` → smoke（Marketplace 或 signed ZIP）→ 从该提交创建注释 tag `vX.Y.Z`。私钥 / Token 只放 Secrets。

## 架构与目录（极简）

```text
apps/jetbrains/plugin/     JB 宿主（Gradle :plugin，Swing 设置页 + 日志窗口）
packages/completion/
  engine-jvm/              Kotlin 引擎（:core）
  contracts/               模板、语言映射、fixtures
```

| | JetBrains |
|---|---|
| 引擎 | Kotlin |
| 密钥 | PasswordSafe |
| 设置 UI | 标准 IntelliJ Configurable（Swing） |
| 存盘 | `autoCompleteSettings.xml` (`RoamingType.DISABLED`) |
| 状态栏菜单 | `JBPopupFactory` 弹出菜单（含 Snooze） |
| 代理 / TLS | IDE `HttpConfigurable` / `CertificateManager` |

补全热路径：触发 → 门控 / 缓存 / 防抖 / 取消 → 裁剪前后文 → HTTP（含行中流式早停）→ 过滤过期结果 → ghost text。默认只发光标附近代码。

行为参考过 [Kilo Code](https://github.com/Kilo-Org/kilocode) 经典补全；本仓库独立重写，见 [NOTICE](../NOTICE)。
