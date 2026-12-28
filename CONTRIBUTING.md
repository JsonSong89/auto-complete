# Contributing

[中文](CONTRIBUTING.zh.md) · [English](CONTRIBUTING.md)

JetBrains inline completion plugin (`:core` + `:plugin`). Independent implementation — no external host bridge, `kilo serve`, accounts, or Agent/Next Edit.

## Develop

Needs **JDK 21**. Commands and signing: **[docs/DEV.en.md](docs/DEV.en.md)**.

```bash
./gradlew :core:test :plugin:test
./gradlew :plugin:verifyPlugin
./scripts/package-local.sh
```

## Layout

| Path | Role |
|---|---|
| `packages/completion/engine-jvm` | Kotlin engine (`:core`) |
| `apps/jetbrains/plugin` | JetBrains host |
| `packages/completion/contracts` | Contracts / fixtures |

## Rules (short)

1. Read `AGENTS.md` and the right doc first (user behaviour → `docs/GUIDE.en.md`; build → `docs/DEV.en.md`).  
2. Keep the engine host-free; no IDE APIs in core packages.  
3. Keep cancellation and generation checks; settings UI must not call provider HTTP directly.  
4. Keys only in PasswordSafe; no secrets, private endpoints, or home paths in the tree (`AGENTS.md`).  
5. User-facing changes update Chinese/English user docs (`README` / `GUIDE`).  
6. Settings UI stays plain Swing (no JCEF / embedded browser).

## PRs

Stay focused; note user impact in `CHANGELOG.md` `[Unreleased]`; prefer `feat:` / `fix:` / `docs:` prefixes. Do not push, publish, or tag unless asked.
