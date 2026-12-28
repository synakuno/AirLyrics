# Как помочь AirLyrics+

[English](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.md) · [Español](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.es.md) · [日本語](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ja.md) · [한국어](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ko.md) · [Français](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.fr.md) · [Deutsch](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.de.md) · [Italiano](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.it.md) · [Русский](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ru.md) · [简体中文](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.zh-CN.md) · [繁體中文](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.zh-TW.md)

> Этот перевод не проверял носитель языка. При расхождениях верной считается [английская версия](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.md). Исправления приветствуются.

AirLyrics+ — неофициальная версия [AirLyrics](https://github.com/AirLyrics/AirLyrics). Это личный проект, который развивается по мере наличия свободного времени. Сообщения об ошибках, идеи и исправления приветствуются — на английском или испанском языке.

## Куда писать

| О чём | Куда |
| --- | --- |
| Проблема или идея, связанная с AirLyrics+ | [Issues этого репозитория](https://github.com/synakuno/AirLyrics-Plus/issues) |
| Ошибка в тексте песни из архива на GitHub | [Issues в ttml-archive-es](https://github.com/synakuno/ttml-archive-es/issues) |
| Проблема, которая возникает и в исходном приложении | [Issues в AirLyrics](https://github.com/AirLyrics/AirLyrics/issues) — после проверки в нём |

Пожалуйста, не сообщайте о проблемах этой версии в исходный проект. Если такое обращение уже есть, добавьте новые сведения в него.

## Что указать

- **Ошибки:** версию AirLyrics+, модель телефона, версию Android, порядок действий, чего вы ожидали и что произошло. Поможет снимок экрана или короткая запись.
- **Проблемы с текстом песни:** также название песни, исполнителя, музыкальное приложение и момент песни. В разделе **Настройки > Тексты > ⚙️ > Последний поиск** видно, что ответил каждый источник.
- **Идеи:** когда это пригодится и как должно работать.
- **Переводы приложения или этого руководства:** язык, экран или документ и текст, который нужно исправить. Японский, корейский, французский, немецкий, итальянский и русский переводы не проверяли носители языка, поэтому помощь здесь нужнее всего.

Не прикладывайте пароли, токены доступа и полные тексты песен, защищённые авторским правом.

<a name="pr"></a>

## Перед отправкой pull request

Если изменение большое, сначала создайте issue, чтобы его обсудить. Изменения, которые касаются не только этой версии, возможно, лучше предложить в исходный AirLyrics.

Просмотрите все изменения сами и убедитесь, что они работают, — это касается и кода, созданного ИИ. Новые надписи в приложении нужно перевести на все его языки.

Для проверок Gradle нужен JDK 17:

```bash
./gradlew :app:testDebugUnitTest -Pairlyrics.skipRustBuild=true
bash scripts/check_android_lint.sh
bash scripts/check_localization.sh
bash scripts/check_architecture_boundaries.sh
```

Если вы меняете поиск текстов, написанный на Rust:

```bash
cd lyrics-core
cargo fmt --check
cargo clippy --all-targets
cargo test
```

Для разбора текстов, хранения, импорта и разрешений есть также [тесты на устройстве](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/instrumentation-tests.md) (на английском). Используйте устройство, на котором данные AirLyrics+ можно удалить.

## Благодарности

Эта версия основана на работе AndSi-327 и всех, кто участвовал в создании AirLyrics. Оттуда взяты следующие переводы:

| Язык | Автор |
| --- | --- |
| Китайский традиционный (Тайвань, `zh-TW`) | [bingxyz](https://github.com/bingxyz) |
| Испанский (`es`) | [NokiaXP](https://github.com/NokiaXP) |
