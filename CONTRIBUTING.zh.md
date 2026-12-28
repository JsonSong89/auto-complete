# 贡献指南

[中文](CONTRIBUTING.zh.md) · [English](CONTRIBUTING.md)

JetBrains 内联补全插件（`:core` + `:plugin`）。独立实现；不引入外部宿主桥、`kilo serve`、账号或 Agent/Next Edit。

## 开发

需要 **JDK 21**。命令与签名见 **[docs/DEV.md](docs/DEV.md)**。

```bash
./gradlew :core:test :plugin:test
./gradlew :plugin:verifyPlugin
./scripts/package-local.sh
```

## 目录

| 路径 | 职责 |
|---|---|
| `packages/completion/engine-jvm` | Kotlin 引擎（`:core`） |
| `apps/jetbrains/plugin` | JetBrains 宿主 |
| `packages/completion/contracts` | 契约 / fixtures |

## 规则（摘要）

1. 先读 `AGENTS.md` 与相关文档（用户行为 → `docs/GUIDE.md`；构建 → `docs/DEV.md`）。  
2. 引擎保持宿主无关；不向 core 塞 IDE API。  
3. 保留取消与 generation 校验；设置页不直连 provider HTTP。  
4. 密钥只进 PasswordSafe；禁止提交密钥、私人 endpoint、家目录路径等（见 `AGENTS.md`）。  
5. 用户可见变更同步中英文用户文档（`README` / `GUIDE`）。  
6. 设置页使用原生 Swing（不引入 JCEF / 内嵌浏览器）。

## PR

聚焦说明；用户可见项写入 `CHANGELOG.md` `[Unreleased]`；建议 `feat:` / `fix:` / `docs:` 前缀。未要求时不要 push / 发布 / 打 tag。
