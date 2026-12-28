# AirLyrics+ への協力

[English](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.md) · [Español](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.es.md) · [日本語](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ja.md) · [한국어](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ko.md) · [Français](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.fr.md) · [Deutsch](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.de.md) · [Italiano](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.it.md) · [Русский](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ru.md) · [简体中文](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.zh-CN.md) · [繁體中文](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.zh-TW.md)

> この翻訳はネイティブスピーカーの確認を受けていません。内容に違いがある場合は[英語版](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.md)が優先されます。誤りの指摘も歓迎します。

AirLyrics+ は [AirLyrics](https://github.com/AirLyrics/AirLyrics) の非公式版です。個人のプロジェクトで、時間の許す範囲で開発しています。不具合の報告、アイデア、修正の提案を歓迎します。英語またはスペイン語でお寄せください。

## どこに書くか

| 内容 | 報告先 |
| --- | --- |
| AirLyrics+ の不具合やアイデア | [このリポジトリの Issues](https://github.com/synakuno/AirLyrics-Plus/issues) |
| GitHub の歌詞アーカイブにある歌詞の誤り | [ttml-archive-es の Issues](https://github.com/synakuno/ttml-archive-es/issues) |
| 元のアプリでも起きる不具合 | [AirLyrics の Issues](https://github.com/AirLyrics/AirLyrics/issues)（元のアプリで確認してから） |

この版の不具合を元のプロジェクトに報告しないでください。同じ内容の Issue がすでにある場合は、そこに新しい情報を追記してください。

## 書いてほしいこと

- **不具合：** AirLyrics+ のバージョン、機種名、Android のバージョン、再現手順、期待した動作、実際の動作。スクリーンショットや短い録画があると助かります。
- **歌詞の問題：** 上記に加えて、曲名、アーティスト名、音楽アプリ、問題が起きる箇所。**設定 > 歌詞 > ⚙️ > 最後の検索**で、各提供元の検索結果を確認できます。
- **アイデア：** どんなときに使うか、どのように動いてほしいか。
- **アプリやこのガイドの翻訳：** 言語、画面または文書の名前、直したい文。日本語、韓国語、フランス語、ドイツ語、イタリア語、ロシア語はネイティブスピーカーの確認を受けていないため、特に助かります。

パスワード、アクセストークン、著作権のある歌詞の全文は添付しないでください。

<a name="pr"></a>

## プルリクエストを送る前に

大きな変更の場合は、先に Issue を立てて相談してください。この版に固有でない変更は、元の AirLyrics のほうが適していることがあります。

AI が生成したコードも含め、差分全体を自分で見直し、正しく動くことを確認してください。アプリに新しい文言を加えるときは、対応するすべての言語の訳が必要です。

Gradle のチェックには JDK 17 を使います。

```bash
./gradlew :app:testDebugUnitTest -Pairlyrics.skipRustBuild=true
bash scripts/check_android_lint.sh
bash scripts/check_localization.sh
bash scripts/check_architecture_boundaries.sh
```

Rust で書かれた歌詞検索を変更した場合：

```bash
cd lyrics-core
cargo fmt --check
cargo clippy --all-targets
cargo test
```

歌詞の解析、保存、インポート、権限に関わる変更には、[実機でのテスト](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/instrumentation-tests.md)（英語）もあります。AirLyrics+ のデータを消してもよい端末を使ってください。

## 謝辞

この版は、AndSi-327 さんと AirLyrics に協力したすべての方の成果をもとにしています。次の翻訳は AirLyrics から引き継いだものです。

| 言語 | 協力者 |
| --- | --- |
| 繁体字中国語（台湾、`zh-TW`） | [bingxyz](https://github.com/bingxyz) |
| スペイン語（`es`） | [NokiaXP](https://github.com/NokiaXP) |
