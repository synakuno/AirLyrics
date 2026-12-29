# Politique de confidentialité d'AirLyrics+

[English](PRIVACY.md) · [Español](PRIVACY.es.md) · [日本語](PRIVACY.ja.md) · [한국어](PRIVACY.ko.md) · [Français](PRIVACY.fr.md) · [Deutsch](PRIVACY.de.md) · [Italiano](PRIVACY.it.md) · [Русский](PRIVACY.ru.md) · [简体中文](PRIVACY.zh-CN.md) · [繁體中文](PRIVACY.zh-TW.md)

> Cette traduction n'a pas été relue par une personne dont c'est la langue maternelle. En cas de différence, la [version anglaise](PRIVACY.md) fait foi. Les corrections sont les bienvenues.

*Dernière mise à jour : 28 décembre 2026*

AirLyrics+ est une modification non officielle d'[AirLyrics](https://github.com/AirLyrics/AirLyrics). Elle affiche les paroles synchronisées du morceau en cours. Cette politique ne concerne qu'AirLyrics+.

## En bref

- Personne derrière AirLyrics+ ne reçoit de données de l'application. Il n'y a ni serveur, ni compte, ni statistiques, ni publicité, ni rapport de plantage.
- Pour trouver des paroles, l'application s'adresse directement aux services activés. Ils reçoivent le morceau et, comme n'importe quel site web, l'adresse IP.
- Tout le reste demeure sur le téléphone.

## Autorisations

Chaque autorisation n'est demandée que lorsqu'une fonction en a besoin.

| Autorisation | À quoi elle sert |
| --- | --- |
| Superposition aux autres applications | Affiche les paroles par-dessus les autres applications |
| Accès aux notifications | Détecte le lecteur, le morceau, l'artiste, l'album, la position et les commandes de la musique en cours. Le contenu des notifications n'est ni enregistré ni envoyé |
| Notifications | Affiche la notification qui maintient les paroles actives, et les paroles dans le lecteur de l'écran verrouillé |
| Accessibilité (facultatif) | Dessine la carte des paroles sur l'écran verrouillé |
| Accès aux données d'utilisation (facultatif) | Vérifie si les applications choisies dans Portée d'affichage sont visibles |
| Internet | Cherche des paroles, télécharge les polices choisies, connecte à Apple Music et cherche des mises à jour |
| Installation d'applications inconnues | Demande à Android d'installer une mise à jour téléchargée depuis l'application |

### L'autorisation d'accessibilité

Elle est désactivée par défaut et ne sert qu'à la carte de l'écran verrouillé. Tant que la carte y est utilisée, l'application vérifie quelles parties de l'interface d'Android sont visibles, d'après leur nom interne, afin de masquer la carte quand les notifications sont ouvertes. Elle ne lit pas leur texte, ne regarde pas les autres applications, ne voit pas ce que vous tapez et n'appuie sur rien à votre place. Rien de ce qu'elle vérifie n'est enregistré ni envoyé.

## Ce qui reste sur le téléphone

Les réglages, le lecteur choisi, les applications de Portée d'affichage, les paroles enregistrées ou en cache, les polices importées et une copie de l'archive de paroles si vous l'utilisez. Les paroles peuvent aussi se trouver dans un dossier que vous avez choisi.

La sauvegarde Android est désactivée pour l'application. Ces données ne quittent le téléphone que si vous les exportez, les partagez ou copiez le dossier.

## Ce qui est envoyé lors de la recherche

Selon le service et la recherche, une requête peut contenir le titre, l'artiste, l'album et la durée du morceau, le texte saisi, ou l'identifiant du morceau ou des paroles dans ce service.

| Service | Quand il est utilisé |
| --- | --- |
| LRCLIB, Musixmatch, NetEase Cloud Music, QQ Music, KuGou, Unison | Lors d'une recherche, s'ils sont activés |
| AMLL TTML DB (hébergé sur GitHub) | Lors d'une recherche, s'il est activé |
| lrc.red, Better Lyrics, LiriQo | Lors d'une recherche, s'ils sont activés. Désactivés au départ |
| Catalogue iTunes et QQ Music | Pour reconnaître un morceau sous d'autres titres |
| Apple Music | Uniquement après la connexion |
| Archive de paroles sur GitHub (`synakuno/ttml-archive-es`) | Uniquement si son interrupteur est activé. L'archive entière est téléchargée et consultée sur le téléphone : GitHub ne sait donc pas quel morceau est en cours |

L'interrupteur de l'archive est activé au départ si l'application est en espagnol, et désactivé dans les autres langues. Tant qu'il est activé, l'application vérifie toutes les quelques minutes s'il y a des changements sur GitHub, au fil des morceaux.

lrc.red, Better Lyrics et LiriQo reçoivent aussi le nom et la version de l'application, comme ces services le demandent. Ce texte est le même sur tous les téléphones et n'identifie personne. LiriQo transmet la recherche à d'autres services de paroles, comme PetitLyrics, Musixmatch ou KuGou.

Cette édition ne contient pas la clé dont la source Spicy Lyrics a besoin : cette source n'est donc pas disponible.

Ces services sont indépendants et ont leur propre politique de confidentialité. Plusieurs ne proposent pas de service officiel pour ce type d'application ; ils peuvent donc changer ou cesser de fonctionner.

## Apple Music

La connexion est facultative et se fait sur la page d'Apple. L'application ne voit pas le mot de passe. Elle conserve sur le téléphone, chiffrés, le jeton d'accès obtenu et la région du store, et n'envoie ce jeton qu'à Apple pour vérifier le compte et demander des paroles. La déconnexion supprime les deux. Les cookies de la page d'Apple peuvent rester dans l'afficheur web d'Android jusqu'à l'effacement des données de l'application.

## Mises à jour et polices

L'application cherche de nouvelles versions sur GitHub environ une fois par jour. Le téléchargement ne commence que si vous touchez **Mettre à jour**, il est vérifié avant d'être utilisé, et Android demande confirmation avant l'installation. Les polices proposées par l'application sont téléchargées depuis GitHub quand vous les choisissez.

## Enfants

L'application ne s'adresse pas aux enfants et ne collecte les données de personne.

## Modifications et contact

Les modifications de cette politique sont publiées dans ce fichier, dont l'historique est public. Les questions peuvent être posées sur [GitHub Issues](https://github.com/synakuno/AirLyrics-Plus/issues).
