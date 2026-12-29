# Informativa sulla privacy di AirLyrics+

[English](PRIVACY.md) · [Español](PRIVACY.es.md) · [日本語](PRIVACY.ja.md) · [한국어](PRIVACY.ko.md) · [Français](PRIVACY.fr.md) · [Deutsch](PRIVACY.de.md) · [Italiano](PRIVACY.it.md) · [Русский](PRIVACY.ru.md) · [简体中文](PRIVACY.zh-CN.md) · [繁體中文](PRIVACY.zh-TW.md)

> Questa traduzione non è stata rivista da un madrelingua. In caso di differenze fa fede la [versione inglese](PRIVACY.md). Le correzioni sono benvenute.

*Ultimo aggiornamento: 28 dicembre 2026*

AirLyrics+ è una modifica non ufficiale di [AirLyrics](https://github.com/AirLyrics/AirLyrics). Mostra il testo sincronizzato del brano in riproduzione. Questa informativa riguarda solo AirLyrics+.

## In breve

- Nessuno dietro AirLyrics+ riceve dati dall'app. Non ci sono server, account, analisi, pubblicità né segnalazioni di arresti anomali.
- Per trovare i testi, l'app comunica direttamente con i servizi attivati. Questi ricevono il brano e, come qualsiasi sito web, l'indirizzo IP.
- Tutto il resto rimane sul telefono.

## Permessi

Ogni permesso viene chiesto solo quando una funzione ne ha bisogno.

| Permesso | A cosa serve |
| --- | --- |
| Mostra sopra altre app | Mostra il testo sopra le altre app |
| Accesso alle notifiche | Rileva il lettore, il brano, l'artista, l'album, la posizione e i comandi della musica in riproduzione. Il contenuto delle notifiche non viene salvato né inviato |
| Notifiche | Mostra la notifica che tiene attivo il testo, e il testo nel lettore della schermata di blocco |
| Accessibilità (facoltativo) | Disegna la scheda del testo sopra la schermata di blocco |
| Accesso ai dati di utilizzo (facoltativo) | Controlla se le app scelte in Ambito di visualizzazione sono visibili |
| Internet | Cerca i testi, scarica i caratteri scelti, accede ad Apple Music e cerca aggiornamenti |
| Installazione di app sconosciute | Chiede ad Android di installare un aggiornamento scaricato dall'app |

### Il permesso di accessibilità

È disattivato per impostazione predefinita e serve solo per la scheda sulla schermata di blocco. Mentre la scheda è in uso lì, l'app controlla quali parti dell'interfaccia di Android sono visibili, in base al loro nome interno, per nascondere la scheda quando le notifiche sono aperte. Non ne legge il testo, non guarda le altre app, non vede cosa scrivi e non preme nulla al posto tuo. Ciò che controlla non viene salvato né inviato.

## Cosa resta sul telefono

Le impostazioni, il lettore scelto, le app di Ambito di visualizzazione, i testi salvati e in cache, i caratteri importati e una copia dell'archivio dei testi se lo usi. I testi possono trovarsi anche in una cartella scelta da te.

Il backup di Android è disattivato per l'app. Questi dati lasciano il telefono solo se li esporti, li condividi o copi la cartella.

## Cosa viene inviato quando si cercano i testi

A seconda del servizio e della ricerca, una richiesta può contenere titolo, artista, album e durata del brano, il testo digitato o l'identificativo del brano o del testo in quel servizio.

| Servizio | Quando viene usato |
| --- | --- |
| LRCLIB, Musixmatch, NetEase Cloud Music, QQ Music, KuGou, Unison | Durante la ricerca, se attivati |
| AMLL TTML DB (ospitato su GitHub) | Durante la ricerca, se attivato |
| lrc.red, Better Lyrics, LiriQo | Durante la ricerca, se attivati. All'inizio sono disattivati |
| Catalogo di iTunes e QQ Music | Per riconoscere un brano con altri titoli |
| Apple Music | Solo dopo l'accesso |
| Archivio di testi su GitHub (`synakuno/ttml-archive-es`) | Solo se il suo interruttore è attivo. L'intero archivio viene scaricato e consultato sul telefono, quindi GitHub non sa quale brano è in riproduzione |

L'interruttore dell'archivio è attivo all'inizio se l'app è in spagnolo e disattivato nelle altre lingue. Finché è attivo, l'app controlla ogni pochi minuti se ci sono novità su GitHub mentre i brani vengono riprodotti.

lrc.red, Better Lyrics e LiriQo ricevono anche il nome e la versione dell'app, come richiesto da questi servizi. Quel testo è uguale su tutti i telefoni e non identifica nessuno. LiriQo inoltra la ricerca ad altri servizi di testi, come PetitLyrics, Musixmatch o KuGou.

Questa edizione non include la chiave necessaria alla fonte Spicy Lyrics, che quindi non è disponibile.

Questi servizi sono indipendenti e hanno le proprie informative sulla privacy. Diversi non offrono un servizio ufficiale per app come questa, quindi possono cambiare o smettere di funzionare.

## Apple Music

L'accesso è facoltativo e avviene sulla pagina di Apple. L'app non vede la password. Conserva sul telefono, cifrati, il token di accesso ottenuto e la regione dello store, e invia il token solo ad Apple per verificare l'account e richiedere i testi. Uscendo dall'account vengono eliminati entrambi. I cookie della pagina di Apple possono restare nel visualizzatore web di Android finché non cancelli i dati dell'app.

## Aggiornamenti e caratteri

L'app cerca nuove versioni su GitHub circa una volta al giorno. Il download parte solo quando tocchi **Aggiorna**, viene verificato prima dell'uso e Android chiede conferma prima dell'installazione. I caratteri offerti dall'app vengono scaricati da GitHub quando li scegli.

## Minori

L'app non è rivolta ai minori e non raccoglie dati di nessuno.

## Modifiche e contatti

Le modifiche a questa informativa sono pubblicate in questo file, la cui cronologia è pubblica. Per le domande c'è [GitHub Issues](https://github.com/synakuno/AirLyrics-Plus/issues).
