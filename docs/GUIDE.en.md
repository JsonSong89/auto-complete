# User guide

[中文](GUIDE.md) · [Project home](../README.en.md)

For **end users**: install, connect a model, tune behaviour. Maintainers: [DEV.en.md](DEV.en.md).

## 1. Install & open settings

| Requires | Install | Open settings |
|---|---|---|
| Platform **2024.2–2026.2+** | [Marketplace](https://plugins.jetbrains.com/plugin/33040-auto-complete) (preferred); or Release **`*-signed.zip`** → Install from Disk | **Settings → Tools → Auto Complete** |

Settings use a standard IntelliJ **Swing** page — no JCEF or embedded browser is required. Logs are available in the **Auto Complete Logs** tool window.

## 2. First setup (~1 minute)

1. Open **Settings → Tools → Auto Complete**, then create a profile on the **Profile** tab (or pick a preset: Ollama, DeepSeek Beta FIM, Mistral Codestral, vLLM / LM Studio)  
2. Fill in **Base URL** and **Model**  
3. If auth is required, enter your **API key** and click **Apply** to write it to IDE secure storage; **Clear Key** deletes it on Apply  
4. Pick a **Prompt template** (`AUTO` if unsure) and click **Test Connection**  

```text
# Local Ollama example
Base URL:  http://127.0.0.1:11434/v1
Model:     qwen2.5-coder:7b
API key:   leave empty if no auth
Template:  AUTO
```

## 3. Recommended services & presets (prefer real FIM)

Inline completion works best with **FIM (Fill-In-the-Middle)**: text before *and* after the cursor. Chat-only servers can use `CHAT` (usually weaker).

| Preset / Service | Example Base URL | Template | Notes |
|---|---|---|---|
| **DeepSeek Beta FIM** | `https://api.deepseek.com/beta` | `CODESTRAL_API` | Official FIM uses the **beta** root; automatically resolves `/completions` when `fimPath` is empty. [Docs](https://api-docs.deepseek.com/guides/fim_completion/) |
| **Mistral Codestral** | `https://codestral.mistral.ai/v1` | `CODESTRAL_API` | Default path `/fim/completions` (`https://api.mistral.ai/v1` also supported). [FIM API](https://docs.mistral.ai/api/endpoint/fim) |
| **Ollama Local** | `http://127.0.0.1:11434/v1` | `AUTO` / `QWEN` / `CODELLAMA`… | Real FIM depends on model |
| **vLLM / LM Studio** | `http://127.0.0.1:8000/v1` | `AUTO` | Local OpenAI-compatible server |

**Note:** template id `DEEPSEEK` is token-style FIM for many self-hosted `/completions` servers — **not** DeepSeek cloud Beta `prompt`+`suffix`. Use `CODESTRAL_API` for cloud FIM (`https://api.deepseek.com/beta` auto-resolves `/completions`).

Put keys **only in the settings page**, never in docs or issues. Non-blank `authHeaderTemplate` must contain `${apiKey}`; extra headers are only for non-sensitive routing metadata and common credential header names are rejected.

## 4. Templates & advanced options

| ID | Typical use | Default path |
|---|---|---|
| `CODESTRAL_API` | Mistral / DeepSeek cloud `prompt`+`suffix` | `/fim/completions` (auto-resolves `/completions` for DeepSeek `/beta`) |
| `QWEN` / `DEEPSEEK` / `STARCODER` | Token-style FIM | `/completions` |
| `CODELLAMA` | Native CodeLlama `<PRE>/<SUF>/<MID>` token FIM | `/completions` |
| `CHAT` | Chat-only | `/chat/completions` |
| `RESPONSES` | Native OpenAI Responses API (supports nested `extraBodyJson` e.g. `{"reasoning":{"effort":"none"}}`) | `/responses` |
| `AUTO` | Infer from model name; else CHAT | auto |

- Paths join Base URL (preserving URL query parameters); advanced fields override `fimPath` / `chatPath` / `completionsPath` / `responsesPath`.
- Advanced also supports **`extraBodyJson`** (JSON object merged into completion request bodies) and **`stopSequences`** (per-profile custom stop strings).
- Defaults: ~128 tokens, temperature 0, 3s completion timeout; probes use ~15s.
- **Streaming early-stop:** when streaming and `firstLineOnlyWhenMidLine` applies mid-line, the client stops as soon as the first non-empty line finishes (`\n`) to cut latency.

## 5. Settings, status bar & logs

### Global

| Setting | Default | Meaning |
|---|---:|---|
| Enabled | on | Master switch |
| Auto trigger | on | Request while typing; **manual trigger** still works if off |
| In comments / strings | on | Cheap heuristic |
| First line mid-line | on | Only first line when cursor is mid-line (with streaming early-stop) |
| Send file path | on | Path in prompt |
| Respect .gitignore / ignore globs | on | Skip noise (also filters recent-file context) |
| Disabled languages | empty | e.g. `markdown, json` |
| Status bar | on | Takes effect immediately when toggled |

**Manual trigger shortcut** (default `Ctrl/Cmd+Shift+Space`) is owned by the IDE Keymap (**Settings → Keymap**).

### Status bar quick menu

Clicking the status bar item opens a popup menu to switch saved profiles, toggle enabled, snooze (15m / 30m / 1h / resume), disable or enable the current file language, open Settings or Logs, and **Clear cache & reset backoff**.

### Profiles

One connection = one profile (Base URL, model, template, timeouts, path overrides, `extraBodyJson`, `stopSequences`). New profiles start **blank** (or seeded from presets).

### Performance defaults

Debounce 150 / 300 / 1000 ms; prefix/suffix 8000 / 2000; max in-flight 1; skip files >512 KB; recent-file context **off** by default (when enabled, respects `.gitignore`, ignore globs, file size limits, and `sendFilePath`).

### Logs

- **Auto Complete Logs** tool window: live log viewer with copy and clear.
- Settings **Logs** tab: log level, retention, prompt-body logging, 401/403 notifications, etc.
- Keys, auth headers, and URL query tokens are redacted.

## 6. Privacy

- Keys stay only in IDE secure storage (PasswordSafe) — never in normal settings, Settings Sync, or logs.  
- By default only nearby code around the cursor; path optional; no whole-repo / recent files by default.  
- Remote endpoint data policy is your responsibility.  

Security: [SECURITY.md](../SECURITY.md)

## 7. Troubleshooting

| Symptom | Try |
|---|---|
| No completions | Check Enabled / auto-trigger / snooze / backoff status; language disabled; file too large or ignored |
| Connection failed | Check Base URL & template match (or use presets); check key & auth header; inspect URL + status in Logs |
| 401 / 403 | Verify key, re-enter it and click **Apply**; confirm cloud base (e.g. DeepSeek `/beta`); saving updated settings/key or clicking **Clear cache & reset backoff** recovers immediately |
| Connected but empty | Try another template (`CODESTRAL_API` / `QWEN` / `CODELLAMA`) or confirm real FIM support |
| Stale ghost text after typing | Should cancel; if not, check logs and open an issue |

Maintainers / architecture summary: [DEV.en.md](DEV.en.md)
