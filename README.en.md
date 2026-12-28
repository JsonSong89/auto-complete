# Auto Complete

[中文](README.md) · [English](README.en.md) · [User guide](docs/GUIDE.en.md)

<p align="center"><img src="docs/assets/logo.svg" width="96" height="96" alt="Auto Complete logo"/></p>

**Bring-your-own model endpoint** AI inline completion (ghost text) for **JetBrains IDEs (2024.2–2026.2+)**. Native Swing settings page with no embedded browser (JCEF) dependency.

| Install (preferred) |
|---|
| **[JetBrains Marketplace](https://plugins.jetbrains.com/plugin/33040-auto-complete)** |

**License:** Apache-2.0 · **Stage:** open-source preview

<p align="center">
  <a href="https://plugins.jetbrains.com/plugin/33040-auto-complete">
    <img alt="Get from JetBrains Marketplace" src="https://img.shields.io/jetbrains/plugin/v/33040-auto-complete.svg?label=JetBrains%20Marketplace&style=for-the-badge" />
  </a>
</p>

## Quick start

1. Install the plugin (Marketplace or signed ZIP from GitHub Releases)  
2. Open **Settings → Tools → Auto Complete**  
3. Create a profile or pick a preset (Ollama, DeepSeek Beta FIM, Mistral Codestral, vLLM / LM Studio) → set model & optional API key (saved when you click **Apply**) → **Test Connection**  
4. Type for ghost text; manual trigger defaults to `Ctrl/Cmd+Shift+Space`  

```text
# Local Ollama example
Base URL:  http://127.0.0.1:11434/v1
Model:     qwen2.5-coder:7b
API key:   leave empty if no auth
Template:  AUTO
```

Recommended FIM providers, full settings, troubleshooting → **[User guide](docs/GUIDE.en.md)**.

## How to use it

- With auto trigger enabled, type normally to show ghost text after the cursor; use the IDE's normal **Tab** acceptance behaviour.
- Continuing to type or moving the cursor cancels stale suggestions. Manual trigger defaults to `Ctrl/Cmd+Shift+Space` and can be rebound in the IDE Keymap.
- Click the status bar for quick actions (switch profiles, toggle enabled, snooze, disable current language, open Settings/Logs, clear cache & reset backoff).

## Features

- OpenAI-compatible HTTP & quick presets (Ollama, DeepSeek Beta FIM, Mistral Codestral, vLLM / LM Studio, gateways, …)
- FIM / chat templates (`CODESTRAL_API`, `QWEN`, `DEEPSEEK`, `STARCODER`, `CODELLAMA`, `CHAT`, `RESPONSES`) & multiple saved profiles
- Adaptive debounce, stale request cancellation, mid-line streaming early-stop, local cache & session stats
- Nearby code only by default; secrets stay in IDE secure storage

## Privacy

Keys never go into ordinary settings, Settings Sync, or logs. No whole-repo upload by default. Security: [SECURITY.md](SECURITY.md).

## Docs

| Audience | Link |
|---|---|
| Users | [User guide](docs/GUIDE.en.md) |
| Maintainers (build / sign / release, JDK 21) | [DEV.en.md](docs/DEV.en.md) |
| Contributors | [CONTRIBUTING.md](CONTRIBUTING.md) · [CHANGELOG](CHANGELOG.md) |

Behaviour informed by classic Kilo Code completion; this tree is an independent implementation — see [NOTICE](NOTICE).
