# Contribuire ad AirLyrics+

[English](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.md) · [Español](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.es.md) · [日本語](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ja.md) · [한국어](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ko.md) · [Français](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.fr.md) · [Deutsch](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.de.md) · [Italiano](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.it.md) · [Русский](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ru.md) · [简体中文](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.zh-CN.md) · [繁體中文](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.zh-TW.md)

> Questa traduzione non è stata rivista da un madrelingua. In caso di differenze fa fede la [versione inglese](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.md). Le correzioni sono benvenute.

AirLyrics+ è un'edizione non ufficiale di [AirLyrics](https://github.com/AirLyrics/AirLyrics). È un progetto personale, portato avanti nel tempo libero. Segnalazioni di errori, idee e correzioni sono benvenute, in inglese o in spagnolo.

## Dove scrivere

| Argomento | Dove |
| --- | --- |
| Un problema o un'idea per AirLyrics+ | [Issue di questo repository](https://github.com/synakuno/AirLyrics-Plus/issues) |
| Un errore in un testo dell'archivio di GitHub | [Issue di ttml-archive-es](https://github.com/synakuno/ttml-archive-es/issues) |
| Un problema che si verifica anche nell'app originale | [Issue di AirLyrics](https://github.com/AirLyrics/AirLyrics/issues), dopo averlo verificato lì |

Non segnalare i problemi di questa edizione al progetto originale. Se esiste già una issue sul tuo caso, aggiungi lì i nuovi dettagli.

## Cosa includere

- **Errori:** la versione di AirLyrics+, il modello del telefono, la versione di Android, i passaggi, cosa ti aspettavi e cosa è successo. Uno screenshot o un breve video possono aiutare.
- **Problemi con un testo:** anche il brano, l'artista, l'app musicale e il punto del brano. In **Impostazioni > Testi > ⚙️ > Ultima ricerca** si vede cosa ha risposto ogni fonte.
- **Idee:** quando la useresti e come dovrebbe funzionare.
- **Traduzioni dell'app o di questa guida:** la lingua, la schermata o il documento e il testo da correggere. Giapponese, coreano, francese, tedesco, italiano e russo non sono stati rivisti da madrelingua, quindi sono le lingue che ne hanno più bisogno.

Non allegare password, token di accesso o testi completi protetti da copyright.

<a name="pr"></a>

## Prima di inviare una pull request

Per una modifica importante, apri prima una issue per parlarne. Le modifiche che non riguardano solo questa edizione potrebbero essere più adatte all'AirLyrics originale.

Rivedi di persona tutte le modifiche e verifica che funzionino, compreso il codice generato dall'IA. I nuovi testi dell'app devono essere tradotti in tutte le sue lingue.

Per i controlli di Gradle si usa JDK 17:

```bash
./gradlew :app:testDebugUnitTest -Pairlyrics.skipRustBuild=true
bash scripts/check_android_lint.sh
bash scripts/check_localization.sh
bash scripts/check_architecture_boundaries.sh
```

Se modifichi la ricerca dei testi, scritta in Rust:

```bash
cd lyrics-core
cargo fmt --check
cargo clippy --all-targets
cargo test
```

Per la lettura dei testi, l'archiviazione, l'importazione o i permessi ci sono anche dei [test su un dispositivo](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/instrumentation-tests.md) (in inglese). Usane uno di cui si possano cancellare i dati di AirLyrics+.

## Ringraziamenti

Questa edizione parte dal lavoro di AndSi-327 e di tutte le persone che hanno contribuito ad AirLyrics. Queste traduzioni vengono da lì:

| Lingua | Autore |
| --- | --- |
| Cinese tradizionale (Taiwan, `zh-TW`) | [bingxyz](https://github.com/bingxyz) |
| Spagnolo (`es`) | [NokiaXP](https://github.com/NokiaXP) |
