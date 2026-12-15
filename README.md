# Shine Roulettinette — Fabric 1.21.5 (v0.6.0)

Mod multijoueur de contraintes aléatoires pour Minecraft Java 1.21.5 : toutes les 5 minutes, une roulette
désigne un joueur et lui attribue une contrainte. **Le mod doit être installé sur le serveur ET sur chaque client**
(Fabric API aussi). Java 21, Fabric Loader ≥ 0.16.10.

## Installation
1. Installe Fabric Loader pour 1.21.5 et **Fabric API** (client et serveur).
2. Dépose `shine-roulettinette-0.6.0.jar` dans le dossier `mods/` du serveur **et** de chaque joueur.
3. En jeu, un opérateur tape `/shine start`.

## Compilation
Il n'y a **pas de JAR précompilé** dans cette livraison (voir « Ce qui reste à valider »).
- Local : Java 21 + Gradle 8.12, puis `gradle build` → `build/libs/shine-roulettinette-0.6.0.jar`.
- Sans environnement de dev : poste ce dossier sur un dépôt GitHub ; l'onglet **Actions**
  (`.github/workflows/build.yml`) compile et fournit le `.jar` en téléchargement.

## Commandes (opérateurs, niveau 2)
| Commande | Fonction |
|---|---|
| `/shine start` | Démarre, ou reprend la partie (y compris après un redémarrage) |
| `/shine stop` | Pause (sauvegardée) |
| `/shine reset` | Efface la partie, les contraintes et la sauvegarde |
| `/shine draw` | Force un tirage avec animation (ignoré si un tirage est déjà en cours) |
| `/shine preview` | Joue la roulette pour toi seul, sans rien attribuer (test du rendu et des sons) |
| `/shine status` / `list` / `rules` | Infos |

## Ce que voient les joueurs
- **Panneau en haut** : mascotte (expression selon l'état), « prochain tirage » en gros, rappel « Nouvelle contrainte
  toutes les 5 min », barre de progression, temps de partie écoulé, niveau actuel (couleur + emblème) et temps avant le niveau suivant.
- **Liste des joueurs** (à gauche) : pour chacun, une rangée d'icônes de contraintes (objet Minecraft + couleur du niveau).
- **Derniers tirages** (à droite) : les 5 derniers (joueur, contrainte, couleur du niveau).
- **Onglet détaillé : maintiens Tab** (touche de liste des joueurs de Minecraft) → « MES CONTRAINTES » cumulées avec
  description, niveau et AUTO/DÉFI, puis le récapitulatif du groupe.
- **Annonce** : bandeau clignotant dans les 30 dernières secondes (+ bip à 30 s et à 10 s).
- **3 - 2 - 1** plein écran (chiffres contourés, onde de choc, mascotte), puis la **roulette** : joueur, puis contrainte,
  ralentissement progressif, flash, carte de révélation à la couleur du niveau, confettis, secousses au niveau Chaos.
- **Bannières** : démarrage, pause, niveau débloqué (avec mascotte et son), roulette épuisée.
- **Touche J** (modifiable dans Options > Contrôles > Shine Roulettinette) : afficher / masquer le HUD.
  Le 3-2-1 et la roulette restent toujours visibles.

## Niveaux (déblocage selon le temps de jeu effectif)
| Niveau | Couleur | Débloqué à | Emblème |
|---|---|---|---|
| 1 Facile | vert | 0 min | émeraude |
| 2 Modéré | jaune-vert | 20 min | teinture verte |
| 3 Difficile | orange | 40 min | poudre de blaze |
| 4 Extrême | rouge | 60 min | TNT |
| 5 Chaos | rouge foncé (pulsant) | 80 min | crâne de wither squelette |

## Sauvegarde
Fichier `shine_roulettinette.json` dans le dossier du monde : temps écoulé, prochain tirage, contraintes de chaque joueur,
niveau débloqué, historique (100 derniers tirages), état de la partie. Écriture atomique toutes les 30 s, à chaque tirage,
changement de niveau, pause et arrêt du serveur. Au redémarrage la partie est restaurée **en pause** (`/shine start`).
Si le serveur s'arrête pendant un 3-2-1 ou une roulette, la contrainte n'avait pas encore été attribuée : un nouveau
tirage démarre ~5 s après la reprise.

## Multijoueur
Le serveur décide du joueur, de la contrainte et du moment, et les applique. Chaque tirage a un numéro : un client qui
reçoit deux fois le même paquet n'anime qu'une fois. `/shine draw` est ignoré pendant un tirage. Les sons de la roulette
et du 3-2-1 sont joués par chaque client en phase avec l'animation ; le serveur ne gère que les voix.

## Sons
16 effets dans `assets/shine_roulettinette/sounds/sfx/` (tic de roulette, bips, annonce, lancement, ralentissement,
sélection du joueur, révélation, un son par niveau, un son Chaos spécial, niveau débloqué, démarrage, pause).
**Ce sont des sons synthétisés provisoires.** Pour en remplacer un : dépose ton `.ogg` mono avec le même nom.
Le script `design/sons_PROVISOIRES/generer_sons.py` les régénère.

## Voix (ta voix synthétique, plus tard)
Voir `voix/SCRIPT_VOIX.md` : dépose les `.ogg` dans `sounds/voice/` avec les noms indiqués. Tant qu'un fichier manque,
l'événement reste silencieux (Minecraft peut afficher un avertissement « missing sound » dans les logs, sans effet).

## Mascotte
Six expressions dans `textures/gui/mascot/` (`happy`, `mischievous`, `surprised`, `scared`, `angry`, `chaos`, en `_64.png`
et `_128.png`). **Seule `happy` est ton dessin d'origine ; les cinq autres sont des versions provisoires** générées
à partir de ton image (`design/mascot_masters_PROVISOIRES/`). Remplace-les par tes dessins en gardant les noms.
Pas de logo séparé dans le projet : `icon.png` est la mascotte.

## Ce qui reste à valider (NON TESTÉ)
Le code a été relu contre l'API 1.21.5 (Yarn) ; il n'a pas encore été lancé en jeu.
Seules la syntaxe Java et la validité des JSON ont été vérifiées. Premier test à faire :
1. Compiler. Si une erreur d'API Minecraft/Fabric 1.21.5 apparaît, la corriger ligne par ligne (les points les plus
   susceptibles : `HudRenderCallback` (déprécié), `DrawContext.drawItem`, `GameOptions.playerListKey`, noms Yarn des objets).
2. Solo : `/shine preview` → roulette, couleurs, icônes, sons.
3. Solo : `/shine start`, `/shine draw` → 3-2-1, attribution, HUD, historique, maintenir Tab.
4. Quitter en pleine partie, rouvrir → `/shine status` ; `/shine start` reprend.
5. Serveur dédié + 2 clients : même roulette, même cible, mêmes listes, mêmes sons.
6. Vérifier que le Tab de Minecraft et le panneau Shine ne se chevauchent pas, sur plusieurs tailles de fenêtre.
7. Vérifier que les sons provisoires conviennent à l'oreille.

## Limites connues
- Les règles marquées DÉFI reposent sur le joueur ; seules sprint, saut, bouclier, lenteur, cécité et plafonds de vie
  sont automatiques (« Interdiction de sauter » côté serveur est peu fiable : à vérifier en test).
- Le compte à rebours se fige quand aucun joueur n'est connecté.
- Les clients sans le mod voient uniquement du texte dans le chat/l'actionbar.
