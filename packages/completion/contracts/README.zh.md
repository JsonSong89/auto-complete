# @auto-complete/shared-spec

[English](README.md)

路径：`packages/completion/contracts` · npm：`@auto-complete/shared-spec`

这里放 Kotlin 引擎与契约测试共用的规则和测试数据。

| 内容 | 作用 |
|---|---|
| `settings.schema.json` | 设置字段约定（导出/快照无密钥） |
| `defaults.json` | 默认样例 |
| `templates.json` | 模板与模型名识别 |
| `language-map.json` | 语言 ID 映射 |
| `testdata/**` | HTTP / prompt / cache 样例 |

改共享语义时：更新这里 → 更新 Kotlin 实现 → 跑测试 → 更新 `docs/GUIDE`（用户可见时）。

**禁止**：样例里出现真实密钥、鉴权头明文、私人 endpoint、用户代码。
