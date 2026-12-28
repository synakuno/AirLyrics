# 參與 AirLyrics+

[English](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.md) · [Español](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.es.md) · [日本語](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ja.md) · [한국어](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ko.md) · [Français](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.fr.md) · [Deutsch](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.de.md) · [Italiano](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.it.md) · [Русский](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ru.md) · [简体中文](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.zh-CN.md) · [繁體中文](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.zh-TW.md)

> 本譯文未經母語者審閱。如有出入，以[英文版](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.md)為準。歡迎指正。

AirLyrics+ 是 [AirLyrics](https://github.com/AirLyrics/AirLyrics) 的非官方版本，由個人利用閒暇時間維護。歡迎以英文或西班牙文回報問題、提出想法或指正錯誤。

## 在哪裡回報

| 內容 | 位置 |
| --- | --- |
| AirLyrics+ 的問題或想法 | [本儲存庫的 Issues](https://github.com/synakuno/AirLyrics-Plus/issues) |
| GitHub 歌詞庫中的歌詞錯誤 | [ttml-archive-es 的 Issues](https://github.com/synakuno/ttml-archive-es/issues) |
| 原版應用程式也會出現的問題 | [AirLyrics 的 Issues](https://github.com/AirLyrics/AirLyrics/issues)（請先在原版中確認） |

請不要向原專案回報本版本的問題。如果已有相關的 Issue，請在其中補充新的資訊。

## 需要提供的資訊

- **錯誤：** AirLyrics+ 版本、手機型號、Android 版本、重現步驟、預期結果和實際結果。附上螢幕截圖或短片會更有幫助。
- **歌詞問題：** 另請提供歌名、歌手、音樂應用程式，以及出現問題的位置。在**設定 > 歌詞 > ⚙️ > 最近一次搜尋**中可以查看各來源的搜尋結果。
- **想法：** 會在什麼情況下使用，以及希望它如何運作。
- **應用程式或本指南的翻譯：** 語言、所在頁面或文件，以及需要修改的文字。日文、韓文、法文、德文、義大利文和俄文尚未經母語者審閱，最需要協助。

請勿附上密碼、存取權杖或受著作權保護的完整歌詞。

<a name="pr"></a>

## 提交 Pull Request 之前

如果變更較大，請先建立 Issue 討論。並非本版本特有的變更，可能更適合提交給原版 AirLyrics。

請自行檢視所有變更並確認能正常運作，AI 產生的程式碼也不例外。應用程式中新增的文字需要提供所有支援語言的版本。

Gradle 檢查使用 JDK 17：

```bash
./gradlew :app:testDebugUnitTest -Pairlyrics.skipRustBuild=true
bash scripts/check_android_lint.sh
bash scripts/check_localization.sh
bash scripts/check_architecture_boundaries.sh
```

如果修改了以 Rust 撰寫的歌詞搜尋：

```bash
cd lyrics-core
cargo fmt --check
cargo clippy --all-targets
cargo test
```

涉及歌詞解析、儲存、匯入或權限時，還可以執行[裝置測試](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/instrumentation-tests.md)（英文）。請使用可以清除 AirLyrics+ 資料的裝置。

## 致謝

本版本以 AndSi-327 和所有 AirLyrics 貢獻者的成果為基礎。以下翻譯來自原版：

| 語言 | 貢獻者 |
| --- | --- |
| 繁體中文（台灣，`zh-TW`） | [bingxyz](https://github.com/bingxyz) |
| 西班牙文（`es`） | [NokiaXP](https://github.com/NokiaXP) |
