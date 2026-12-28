# Auto Complete

[中文](README.md) · [English](README.en.md) · [使用指南](docs/GUIDE.md)

<p align="center"><img src="docs/assets/logo.svg" width="96" height="96" alt="Auto Complete logo"/></p>

**自己接模型服务** 的 AI 行内补全（ghost text），IntelliJ IDEA 插件（2024.2–2026.2+）。原生 Swing 设置页，无内嵌浏览器（JCEF）依赖。

| 安装（推荐） |
|---|
| **[JetBrains Marketplace](https://plugins.jetbrains.com/plugin/33040-auto-complete)** |

**许可：** Apache-2.0 · **阶段：** 开源预览

<p align="center">
  <a href="https://plugins.jetbrains.com/plugin/33040-auto-complete">
    <img alt="Get from JetBrains Marketplace" src="https://img.shields.io/jetbrains/plugin/v/33040-auto-complete.svg?label=JetBrains%20Marketplace&style=for-the-badge" />
  </a>
</p>

## 快速开始

1. 安装插件（Marketplace 或 Release 的签名 ZIP）  
2. 打开 **设置 → 工具 → Auto Complete**  
3. 新建配置或选择预设（Ollama / DeepSeek Beta FIM / Mistral Codestral / vLLM / LM Studio）→ 填写模型与可选 API Key（点 **应用** 保存）→ **测试连接**  
4. 写代码看 ghost text；手动触发默认 `Ctrl/Cmd+Shift+Space`  

```text
# 本地 Ollama 示例
Base URL:  http://127.0.0.1:11434/v1
Model:     qwen2.5-coder:7b
API Key:   无鉴权则留空
模板:       AUTO
```

推荐 FIM 服务、全部设置说明与排错 → **[使用指南](docs/GUIDE.md)**。

## 使用说明

- 开启自动触发后，正常输入会在光标后显示 ghost text；按 IDE 默认 **Tab** 接受。
- 继续输入或移动光标会取消过期建议；手动触发默认 `Ctrl/Cmd+Shift+Space`，可在 IDE Keymap 改键。
- 点击状态栏可打开快捷菜单（切配置、启停、暂停、按语言禁用、打开设置/日志、清空缓存与退避等）。

## 能做什么

- OpenAI 兼容接口与快速预设（Ollama、DeepSeek Beta FIM、Mistral Codestral、vLLM / LM Studio、自定义网关等）
- FIM / Chat 模板（含 `CODESTRAL_API`、`QWEN`、`DEEPSEEK`、`STARCODER`、`CODELLAMA`、`CHAT`、`RESPONSES`）与多套已保存配置
- 防抖、取消过时请求、行中流式早停、本地缓存与会话统计
- 默认只发光标附近代码；密钥只在 IDE 安全存储

## 隐私

密钥不进普通配置 / Settings Sync / 日志。默认不上传全仓库。安全报告：[SECURITY.zh.md](SECURITY.zh.md)。

## 文档

| 读者 | 链接 |
|---|---|
| 用户 | [使用指南](docs/GUIDE.md) |
| 维护者（构建 / 签名 / 发版，JDK 21） | [DEV.md](docs/DEV.md) |
| 贡献 | [CONTRIBUTING.zh.md](CONTRIBUTING.zh.md) · [CHANGELOG](CHANGELOG.md) |

行为参考过经典 Kilo Code 补全思路；本仓库为独立实现，见 [NOTICE](NOTICE)。
