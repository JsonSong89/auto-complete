# @auto-complete/shared-spec

[中文](README.zh.md)

Path: `packages/completion/contracts` · npm: `@auto-complete/shared-spec`

Shared **rules and fixtures** for the Kotlin engine and contract tests.

| Item | Role |
|---|---|
| `settings.schema.json` | Settings shape (no secrets in export) |
| `defaults.json` | Default sample |
| `templates.json` | Templates & model-name hints |
| `language-map.json` | Language ids |
| `testdata/**` | HTTP / prompt / cache samples |

When shared semantics change: update here → engine → tests → `docs/GUIDE` when user-visible.

**Never** put real keys, auth headers, private endpoints, or user code in samples.
