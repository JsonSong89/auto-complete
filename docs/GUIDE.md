# 使用指南

[English](GUIDE.en.md) · [项目主页](../README.md)

给**普通用户**：安装后如何配置、接模型、调行为。维护者请看 [DEV.md](DEV.md)。

## 1. 安装与打开设置

| 要求 | 安装 | 打开设置 |
|---|---|---|
| 平台 **2024.2–2026.2+** | [Marketplace](https://plugins.jetbrains.com/plugin/33040-auto-complete)（优先）；或 Release 的 **`*-signed.zip`** → 从磁盘安装 | **设置 → 工具 → Auto Complete** |

设置页是标准 IntelliJ **Swing** 配置页，不需要 JCEF / 内嵌浏览器。日志在 **Auto Complete Logs** 工具窗口（底部工具栏）查看。

## 2. 第一次配置（约 1 分钟）

1. 打开 **设置 → 工具 → Auto Complete**，在 **配置** 页新建配置（或选择预设：Ollama / DeepSeek Beta FIM / Mistral Codestral / vLLM / LM Studio）  
2. 填写 **Base URL**、**模型**  
3. 需要鉴权时输入 **API Key**，点击 **应用** 保存到 IDE 安全存储；**清除密钥** 会在应用后删除  
4. 选 **提示模板**（不确定选 `AUTO`），点 **测试连接**  

```text
# 本地 Ollama 示例
Base URL:  http://127.0.0.1:11434/v1
Model:     qwen2.5-coder:7b
API Key:   无鉴权则留空
模板:       AUTO
```

## 3. 推荐服务与预设（优先真 FIM）

行内补全效果最好时，服务端支持 **FIM（中间填充）**：同时接收光标前、后代码。只有 Chat 时用模板 `CHAT`，质量通常弱于真 FIM。

| 预设 / 服务 | Base URL 示例 | 模板 | 说明 |
|---|---|---|---|
| **DeepSeek Beta FIM** | `https://api.deepseek.com/beta` | `CODESTRAL_API` | 官方 FIM 用 **beta** 根；留空 `fimPath` 时自动解析为 `/completions`。[文档](https://api-docs.deepseek.com/guides/fim_completion/) |
| **Mistral Codestral** | `https://codestral.mistral.ai/v1` | `CODESTRAL_API` | 默认路径 `/fim/completions`（亦支持 `https://api.mistral.ai/v1`）。[FIM API](https://docs.mistral.ai/api/endpoint/fim) |
| **Ollama 本地** | `http://127.0.0.1:11434/v1` | `AUTO` / `QWEN` / `CODELLAMA`… | 是否真 FIM 取决于模型 |
| **vLLM / LM Studio** | `http://127.0.0.1:8000/v1` | `AUTO` | 本地 OpenAI 兼容服务 |

**注意：** 模板名 `DEEPSEEK` 是自建 token 式 FIM，**不等于** DeepSeek 云 Beta 的 `prompt`+`suffix`；云 FIM 请用 `CODESTRAL_API`。

密钥**只填设置页**，不要写进文档或 Issue。`authHeaderTemplate` 非空时必须包含 `${apiKey}` 占位符；额外 Headers 仅用于非敏感路由元数据，常见凭据头名会被拒绝。

## 4. 补全模板与高级选项

| 模板 | 常见用途 | 默认路径 |
|---|---|---|
| `CODESTRAL_API` | Mistral / DeepSeek 云等 `prompt`+`suffix` | `/fim/completions`（DeepSeek `/beta` 自动解析为 `/completions`） |
| `QWEN` / `DEEPSEEK` / `STARCODER` | 各类 token 式 FIM | `/completions` |
| `CODELLAMA` | CodeLlama 原生 `<PRE>/<SUF>/<MID>` token 式 FIM | `/completions` |
| `CHAT` | 仅 chat 的服务 | `/chat/completions` |
| `RESPONSES` | OpenAI 原生 Responses API（支持 `extraBodyJson` 如 `{"reasoning":{"effort":"none"}}`） | `/responses` |
| `AUTO` | 按模型名猜测，猜不到用 CHAT | 自动 |

- 路径相对 Base URL 拼接（自动保留 URL query 参数）；高级里可自定义 `fimPath` / `chatPath` / `completionsPath` / `responsesPath`。
- 高级里还支持 **`extraBodyJson`**（合并进请求体的 JSON 对象）与 **`stopSequences`**（按配置追加自定义停止词）。
- 默认约 128 token、温度 0、补全超时 3 秒、探测超时 15 秒。
- **流式早停**：开启流式响应且处于行中（`firstLineOnlyWhenMidLine` 生效）时，收到首个非空行换行符即提前停止流并返回。

## 5. 常用设置、状态栏与日志

### 全局

| 设置 | 默认 | 说明 |
|---|---:|---|
| 启用 | 开 | 总开关 |
| 自动触发 | 开 | 边输入边请求；关了仍可**手动触发** |
| 注释 / 字符串中补全 | 开 | 轻量启发式，非完整解析 |
| 行中仅首行 | 开 | 光标在行中时只显示首行建议（流式下可早停） |
| 发送文件路径 | 开 | 是否把路径放进 prompt |
| 遵循 .gitignore / 忽略规则 | 开 | 跳过无关路径（同样过滤最近文件上下文） |
| 禁用语言 | 空 | 如 `markdown, json` |
| 显示状态栏 | 开 | 关闭后即时隐藏 |

**手动触发快捷键**（默认 `Ctrl/Cmd+Shift+Space`）由 IDE Keymap 管理，可在 **设置 → 键盘映射** 修改。

### 状态栏快捷菜单

点击状态栏图标可打开快捷操作菜单：切换已保存配置、启停总开关、暂停补全（15 分钟 / 30 分钟 / 1 小时 / 恢复）、禁用或启用当前文件语言、打开设置/日志、**清空缓存并重置退避**。

### 已保存配置（profile）

一套连接 = 一个 profile（Base URL、模型、模板、超时、路径覆盖、`extraBodyJson`、`stopSequences` 等）。新建默认**空白**（或通过预设填充）。

### 性能相关（默认够用）

防抖 150 / 300 / 1000 ms；前后缀 8000 / 2000 字符；并发 1；文件 >512KB 跳过；最近打开文件上下文**默认关**（开启后也会遵循 `.gitignore`、忽略规则、文件大小与路径开关）。

### 日志

- **Auto Complete Logs** 工具窗口：实时查看日志，支持复制与清空。
- 设置页 **日志** 页：日志级别、保留条数、是否记录 prompt 正文、401/403 通知等。
- 密钥、鉴权头与 URL query token 均会脱敏。

## 6. 隐私

- 密钥只在 IDE 安全存储（PasswordSafe），不进普通配置、Settings Sync 或日志。  
- 默认只发当前文件光标附近代码；路径可关；不默认全仓库 / 最近文件。  
- 远程 endpoint 的数据处理策略由你自行确认。  

安全报告：[SECURITY.zh.md](../SECURITY.zh.md)

## 7. 出问题

| 现象 | 建议 |
|---|---|
| 无补全 | 检查总开关 / 自动触发 / snooze / 退避状态；语言是否禁用；文件是否过大或被 ignore |
| 连接失败 | 检查 Base URL 与模板匹配（或使用预设）；检查密钥与鉴权头；看日志里的 URL 与状态码 |
| 401 / 403 | 核对密钥并重新输入后点 **应用**；确认云服务 Base URL（如 DeepSeek `/beta`）；保存正确配置或点「清空缓存并重置退避」即可立即恢复 |
| 通了无建议 | 换模板（如 `CODESTRAL_API` / `QWEN` / `CODELLAMA`）或确认模型真支持 FIM |
| 继续输入后旧建议闪回 | 应自动取消；若仍出现请看日志并开 Issue |

维护者 / 架构摘要：[DEV.md](DEV.md)
