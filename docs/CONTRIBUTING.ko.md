# AirLyrics+에 기여하기

[English](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.md) · [Español](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.es.md) · [日本語](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ja.md) · [한국어](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ko.md) · [Français](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.fr.md) · [Deutsch](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.de.md) · [Italiano](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.it.md) · [Русский](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ru.md) · [简体中文](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.zh-CN.md) · [繁體中文](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.zh-TW.md)

> 이 번역은 원어민의 검토를 받지 않았습니다. 내용이 다르면 [영어판](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.md)을 기준으로 합니다. 잘못된 부분을 알려 주시면 감사하겠습니다.

AirLyrics+는 [AirLyrics](https://github.com/AirLyrics/AirLyrics)의 비공식 버전입니다. 개인 프로젝트이며 시간이 되는 대로 관리하고 있습니다. 버그 신고, 아이디어, 수정 제안을 환영합니다. 영어나 스페인어로 작성해 주세요.

## 어디에 남기면 되나요

| 내용 | 위치 |
| --- | --- |
| AirLyrics+의 문제나 아이디어 | [이 저장소의 Issues](https://github.com/synakuno/AirLyrics-Plus/issues) |
| GitHub 가사 아카이브에 있는 가사의 오류 | [ttml-archive-es의 Issues](https://github.com/synakuno/ttml-archive-es/issues) |
| 원본 앱에서도 발생하는 문제 | [AirLyrics의 Issues](https://github.com/AirLyrics/AirLyrics/issues) (원본 앱에서 먼저 확인한 뒤) |

이 버전의 문제를 원본 프로젝트에 신고하지 말아 주세요. 같은 내용의 이슈가 이미 있다면 그곳에 새로운 정보를 덧붙여 주세요.

## 포함할 내용

- **버그:** AirLyrics+ 버전, 휴대폰 모델, Android 버전, 재현 방법, 기대한 결과와 실제 결과. 스크린샷이나 짧은 영상이 있으면 도움이 됩니다.
- **가사 문제:** 위 내용과 함께 곡명, 아티스트, 음악 앱, 문제가 생기는 부분. **설정 > 가사 > ⚙️ > 마지막 검색**에서 각 출처의 검색 결과를 볼 수 있습니다.
- **아이디어:** 언제 쓰고 싶은지, 어떻게 작동하면 좋을지.
- **앱이나 이 안내서의 번역:** 언어, 화면 또는 문서, 고쳐야 할 문장. 일본어, 한국어, 프랑스어, 독일어, 이탈리아어, 러시아어는 원어민의 검토를 받지 않아 도움이 가장 필요합니다.

비밀번호, 액세스 토큰, 저작권이 있는 가사 전문은 첨부하지 마세요.

<a name="pr"></a>

## 풀 리퀘스트를 보내기 전에

큰 변경이라면 먼저 이슈를 열어 의논해 주세요. 이 버전에만 해당하지 않는 변경은 원본 AirLyrics에 더 어울릴 수 있습니다.

AI가 생성한 코드를 포함해 변경 사항 전체를 직접 검토하고 제대로 작동하는지 확인해 주세요. 앱에 새로 추가하는 문구는 앱이 지원하는 모든 언어로 준비해야 합니다.

Gradle 검사에는 JDK 17을 사용합니다.

```bash
./gradlew :app:testDebugUnitTest -Pairlyrics.skipRustBuild=true
bash scripts/check_android_lint.sh
bash scripts/check_localization.sh
bash scripts/check_architecture_boundaries.sh
```

Rust로 작성된 가사 검색을 수정했다면:

```bash
cd lyrics-core
cargo fmt --check
cargo clippy --all-targets
cargo test
```

가사 분석, 저장, 가져오기, 권한과 관련된 변경에는 [기기 테스트](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/instrumentation-tests.md)(영어)도 있습니다. AirLyrics+ 데이터를 지워도 되는 기기를 사용하세요.

## 감사의 말

이 버전은 AndSi-327 님과 AirLyrics에 기여한 모든 분의 작업을 바탕으로 합니다. 다음 번역은 AirLyrics에서 가져온 것입니다.

| 언어 | 기여자 |
| --- | --- |
| 중국어 번체(대만, `zh-TW`) | [bingxyz](https://github.com/bingxyz) |
| 스페인어(`es`) | [NokiaXP](https://github.com/NokiaXP) |
