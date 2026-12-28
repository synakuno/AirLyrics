# 参与 AirLyrics+

[English](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.md) · [Español](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.es.md) · [日本語](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ja.md) · [한국어](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ko.md) · [Français](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.fr.md) · [Deutsch](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.de.md) · [Italiano](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.it.md) · [Русский](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ru.md) · [简体中文](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.zh-CN.md) · [繁體中文](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.zh-TW.md)

> 本译文未经母语者审校。如有出入，以[英文版](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.md)为准。欢迎指正。

AirLyrics+ 是 [AirLyrics](https://github.com/AirLyrics/AirLyrics) 的非官方版本，由个人利用业余时间维护。欢迎用英语或西班牙语反馈问题、提出想法或指正错误。

## 在哪里反馈

| 内容 | 位置 |
| --- | --- |
| AirLyrics+ 的问题或想法 | [本仓库的 Issues](https://github.com/synakuno/AirLyrics-Plus/issues) |
| GitHub 歌词库中的歌词错误 | [ttml-archive-es 的 Issues](https://github.com/synakuno/ttml-archive-es/issues) |
| 原版应用中也会出现的问题 | [AirLyrics 的 Issues](https://github.com/AirLyrics/AirLyrics/issues)（请先在原版中确认） |

请不要向原项目反馈本版本的问题。如果已有相关 Issue，请在其中补充新的信息。

## 需要提供的信息

- **Bug：** AirLyrics+ 版本、手机型号、Android 版本、复现步骤、预期结果和实际结果。附上截图或短视频会更有帮助。
- **歌词问题：** 另请提供歌名、歌手、音乐应用以及出现问题的位置。在**设置 > 歌词 > ⚙️ > 最近一次搜索**中可以查看各来源的搜索结果。
- **想法：** 会在什么情况下使用，以及希望它如何工作。
- **应用或本指南的翻译：** 语言、所在页面或文档，以及需要修改的文字。日语、韩语、法语、德语、意大利语和俄语尚未经母语者审校，最需要帮助。

请勿附上密码、访问令牌或受版权保护的完整歌词。

<a name="提交-pr-前"></a>

## 提交 Pull Request 之前

如果改动较大，请先创建 Issue 进行讨论。并非本版本特有的改动，可能更适合提交给原版 AirLyrics。

请自行审阅全部改动并确认其正常工作，AI 生成的代码也不例外。应用中新增的文字需要提供所有已支持语言的版本。

Gradle 检查使用 JDK 17：

```bash
./gradlew :app:testDebugUnitTest -Pairlyrics.skipRustBuild=true
bash scripts/check_android_lint.sh
bash scripts/check_localization.sh
bash scripts/check_architecture_boundaries.sh
```

如果修改了用 Rust 编写的歌词搜索：

```bash
cd lyrics-core
cargo fmt --check
cargo clippy --all-targets
cargo test
```

涉及歌词解析、存储、导入或权限时，还可以运行[设备测试](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/instrumentation-tests.md)（英文）。请使用可以清除 AirLyrics+ 数据的设备。

## 致谢

本版本基于 AndSi-327 以及所有 AirLyrics 贡献者的成果。以下翻译来自原版：

| 语言 | 贡献者 |
| --- | --- |
| 繁体中文（台湾，`zh-TW`） | [bingxyz](https://github.com/bingxyz) |
| 西班牙语（`es`） | [NokiaXP](https://github.com/NokiaXP) |
