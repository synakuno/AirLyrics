# Contribuer à AirLyrics+

[English](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.md) · [Español](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.es.md) · [日本語](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ja.md) · [한국어](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ko.md) · [Français](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.fr.md) · [Deutsch](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.de.md) · [Italiano](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.it.md) · [Русский](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.ru.md) · [简体中文](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.zh-CN.md) · [繁體中文](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.zh-TW.md)

> Cette traduction n'a pas été relue par une personne dont c'est la langue maternelle. En cas de différence, la [version anglaise](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/CONTRIBUTING.md) fait foi. Les corrections sont les bienvenues.

AirLyrics+ est une édition non officielle d'[AirLyrics](https://github.com/AirLyrics/AirLyrics). C'est un projet personnel, maintenu selon le temps disponible. Les signalements de bugs, les idées et les corrections sont les bienvenus, en anglais ou en espagnol.

## Où écrire

| Sujet | Où |
| --- | --- |
| Un problème ou une idée pour AirLyrics+ | [Issues de ce dépôt](https://github.com/synakuno/AirLyrics-Plus/issues) |
| Une erreur dans des paroles de l'archive GitHub | [Issues de ttml-archive-es](https://github.com/synakuno/ttml-archive-es/issues) |
| Un problème qui se produit aussi dans l'application d'origine | [Issues d'AirLyrics](https://github.com/AirLyrics/AirLyrics/issues), après l'y avoir vérifié |

Merci de ne pas signaler les problèmes de cette édition au projet d'origine. Si une issue décrit déjà votre cas, ajoutez-y les nouvelles informations.

## Ce qu'il faut indiquer

- **Bugs :** la version d'AirLyrics+, le modèle du téléphone, la version d'Android, les étapes, ce que vous attendiez et ce qui s'est passé. Une capture d'écran ou une courte vidéo peut aider.
- **Problèmes de paroles :** en plus, le titre, l'artiste, l'application de musique et le moment du morceau. **Réglages > Paroles > ⚙️ > Dernière recherche** montre ce que chaque source a répondu.
- **Idées :** dans quel cas vous vous en serviriez et comment cela devrait fonctionner.
- **Traductions de l'application ou de ce guide :** la langue, l'écran ou le document, et le texte à corriger. Le japonais, le coréen, le français, l'allemand, l'italien et le russe n'ont pas été relus par des locuteurs natifs : ce sont les langues qui en ont le plus besoin.

Ne joignez pas de mots de passe, de jetons d'accès ni de paroles complètes protégées par le droit d'auteur.

<a name="pr"></a>

## Avant d'envoyer une pull request

Pour un changement important, ouvrez d'abord une issue afin d'en discuter. Les changements qui ne sont pas propres à cette édition ont peut-être davantage leur place dans l'AirLyrics d'origine.

Relisez vous-même toutes les modifications et vérifiez qu'elles fonctionnent, y compris le code généré par une IA. Tout nouveau texte de l'application doit être traduit dans chacune de ses langues.

Les vérifications Gradle utilisent JDK 17 :

```bash
./gradlew :app:testDebugUnitTest -Pairlyrics.skipRustBuild=true
bash scripts/check_android_lint.sh
bash scripts/check_localization.sh
bash scripts/check_architecture_boundaries.sh
```

Si vous modifiez la recherche de paroles, écrite en Rust :

```bash
cd lyrics-core
cargo fmt --check
cargo clippy --all-targets
cargo test
```

Pour la lecture des paroles, le stockage, l'importation ou les autorisations, il existe aussi des [tests sur un appareil](https://github.com/synakuno/AirLyrics-Plus/blob/main/docs/instrumentation-tests.md) (en anglais). Utilisez un appareil dont les données d'AirLyrics+ peuvent être effacées.

## Remerciements

Cette édition part du travail d'AndSi-327 et de toutes les personnes qui ont contribué à AirLyrics. Ces traductions en proviennent :

| Langue | Contributeur |
| --- | --- |
| Chinois traditionnel (Taïwan, `zh-TW`) | [bingxyz](https://github.com/bingxyz) |
| Espagnol (`es`) | [NokiaXP](https://github.com/NokiaXP) |
