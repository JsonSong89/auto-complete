# AGENTS.md

Guidance for agents and contributors working in `auto-complete`.

## Product and topology

Auto Complete is a bring-your-own-endpoint AI inline completion plugin for JetBrains IDEs:

- **Host:** `apps/jetbrains/plugin/` (Gradle `:plugin`), standard Swing Settings Configurable + Swing Logs tool window.
- **Engine:** `packages/completion/engine-jvm/` (Kotlin/JVM, Gradle `:core`).
- **Shared:** `packages/completion/contracts/` templates, language map, fixtures.

Single-process Kotlin. No JCEF / embedded browser, no VS Code host, no external RPC bridge. See `NOTICE`.

User-facing docs (Chinese/English pairs): root `README.md` / `README.en.md`, then **`docs/GUIDE.md` / `docs/GUIDE.en.md`**. Maintainer build/sign/release: **`docs/DEV.md` / `docs/DEV.en.md`**. Index: `docs/README.md`.

## Stage and distribution

Open-source preview:

- **JetBrains (preferred):** [Marketplace plugin 33040](https://plugins.jetbrains.com/plugin/33040-auto-complete). Fallback: GitHub Release **`*-signed.zip`** (Install from Disk).
- CI builds **signed** JetBrains ZIPs only when `CERTIFICATE_CHAIN` + `PRIVATE_KEY` secrets are set; unsigned ZIPs are not release artifacts. `v*` tags create GitHub Releases; optional `publishPlugin` with `PUBLISH_TOKEN`.
- Do not commit Marketplace/signing tokens, private keys, API keys, or private endpoints.

## Required reading before meaningful changes

1. `docs/GUIDE.md` (user-facing behaviour, settings, providers)
2. `docs/DEV.md` (layout, build, sign, release)
3. `CONTRIBUTING.md`

## Hard constraints

- No JCEF / embedded browser dependency; settings and logs are plain Swing.
- Do not store API keys in plain XML, settings JSON, snapshots, exports, fixtures, or logs.
- **Do not commit personal privacy or machine environment:** home directories (`/Users/…`, `C:\Users\…`), private emails, phone numbers, real API keys/tokens, LAN IPs, private/corporate endpoints, local absolute paths to this clone, or machine hostnames. Use localhost examples (`http://127.0.0.1:11434/v1`) and public project URLs only.
- Do not perform HTTP or large text work on the JetBrains EDT.
- Do not default to whole-file, whole-repository, or recent-file context.
- Settings UI must not directly call user provider HTTP: probes go through the plugin service/engine client.
- Preserve cancellation and generation checks; cancellation is a normal path.
- JetBrains minimum remains 2024.2 / `pluginSinceBuild=242` unless `docs/GUIDE.md` / `docs/DEV.md` and tests are deliberately updated.
- No Agent/Next Edit product scope in the completion path.
- i18n: add keys to all catalogs (en / zh / ja / ko); never leave a locale empty.

## After every fix: local repackage

When a fix or UI change is done (especially settings UI, plugin), **repackage locally** so installable artifacts match the tree:

```bash
./scripts/package-local.sh
```

Artifact: `apps/jetbrains/plugin/build/distributions/auto-complete-*.zip` (or `*-signed.zip` when signing env is set).

## Local verification

```bash
./gradlew :core:test :plugin:test
./gradlew :plugin:verifyPlugin
./scripts/package-local.sh
```

`package-local.sh` builds the plugin ZIP and runs `:core:test` plus ZIP integrity checks; it does not replace the full test set.

## Git

- Use conventional commit prefixes where practical: `feat:`, `fix:`, `docs:`, `chore:`, `test:`.
- Release commits use `chore(release): X.Y.Z`; annotated tags use `vX.Y.Z`.
- Do not push, tag, publish, or force-push without explicit user direction.
