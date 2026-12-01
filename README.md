# CobblePulse Tools

Outils de CobblePulse inspirés de Pixelmon, pour Minecraft 1.21.1 (Fabric) et Cobblemon 1.8.4. Nécessite Accessories (déjà requis par Mega Showdown). Le même jar va sur le serveur et dans le modpack (les blocs sont enregistrés des deux côtés).

## Contenu

### Movement Plate
- Propulse toute entité posée dessus (joueur, mob, Pokémon, objet) dans le sens de la flèche et la recentre sur l'axe de la plaque.
- Posée, elle pointe dans la direction où regarde le joueur. Les plaques s'enchaînent ; l'élan continue un peu après la dernière plaque.
- **Boucles interdites** (anti-AFK) :
  - à la pose, une plaque qui fermerait une boucle (deux plaques face à face, carré, circuit…) est refusée avec un message ;
  - en jeu, une boucle construite autrement (`/setblock`, structure, WorldEdit, ou trou franchi grâce à l'élan) est détectée : l'entité qui repasse sur une plaque déjà traversée pendant le même trajet est arrêtée et n'est plus poussée tant qu'elle ne quitte pas les plaques (1 s hors des plaques termine un trajet).
- Pioche nécessaire pour la récupérer. Waterloggable.
- Recette : colorant vert citron, 2 redstone, lampe à redstone, lingot de fer.

### Stick Plate
- Ralentit comme le sable des âmes (on peut sauter) et arrête net une entité lancée par une Movement Plate.
- Recette : 2 sable des âmes, colorant bleu, 2 redstone, lampe à redstone, lingot de fer.

### Ascenseur
- Debout sur un ascenseur : **sauter** emmène au prochain ascenseur au-dessus, dans la même colonne ; **s'accroupir** emmène au prochain en dessous. Un appui = un étage.
- Distance maximale entre deux ascenseurs : `elevator_max_distance` dans `tools.json` (10 blocs par défaut, comme Pixelmon ; de 2 à 384).
- Un ascenseur sans place libre au-dessus (2 blocs pour un joueur) est sauté. Rien au-dessus ou en dessous dans la portée : message dans la barre d'action.
- Marche aussi avec un tapis posé dessus. Pas en vol créatif, ni à dos de monture.
- Recette : 8 lingots de fer autour d'une redstone. Pioche nécessaire.

### Leurres (82 leurres + 2 pendentifs vides)
Inspirés de Pixelmon, adaptés à Cobblemon et Accessories. Un leurre agit **uniquement porté dans l'emplacement « Leurre »** d'Accessories (emplacement dédié, sans conflit avec Mega Showdown) et **s'use au temps passé porté** : 5 min (faible) ou 10 min (fort) par défaut. Épuisé, il quitte l'emplacement et un **Pendentif en argent vide** (faible) ou **en or vide** (fort) arrive dans l'inventaire (au sol si l'inventaire est plein).

| Catégorie | Effet (défaut faible / fort) |
|---|---|
| Type (18) | ×1,25 / ×2,5 apparitions des Pokémon du type |
| Groupe d'œuf (14, hors Inconnu) | ×1,25 / ×2,5 apparitions du groupe |
| EV (6 stats) | ×1,25 / ×2,5 apparitions des Pokémon qui donnent ces EV |
| Talent caché | 1,3 % / 1,8 % de chances qu'un Pokémon apparu ait son talent caché (Cobblemon n'en donne jamais à l'état sauvage) |
| Shiny | chances de shiny ×1,3 / ×1,8 |
| Boss | chance de promotion en Boss ×1,25 / ×1,75 (CobblePulse Utils 1.6.2+) |

- Les espèces de **datapacks et d'autres mods** sont traitées comme celles de Cobblemon (types, groupes d'œuf, EV et talents lus dans leur fichier d'espèce, forme comprise).
- Le leurre porté s'affiche comme un **effet de statut** (« Leurre : Pokémon Feu », niveau II pour un fort) avec son temps restant ; purement visuel.
- Info-bulle : effet, temps restant, réparable ou non. Barre sous l'icône = temps restant. Avertissement à 30 s, message à l'épuisement.
- **Non enchantables** (table refusée, enchantement retiré s'il arrive autrement). Pas de durabilité vanilla : ni enclume, ni meule, ni Raccommodage.
- `/repair` (CobblePulse Utils) : répare un leurre seulement si `allow_repair` l'autorise (faibles oui, forts non par défaut).
- Recettes (JSON modifiables, `data/cobblepulse_tools/recipe/lures/`) :
  - pendentif vide : 2 ficelles + 4 lingots (fer : argent, or : or) ;
  - leurre faible : pendentif en argent + lingot de fer + baie Oran + ingrédients ; fort : pendentif en or + lingot d'or + baie Sitrus + ingrédients ;
  - type : Tera Shard du type (Mega Showdown) + baie de résistance du type (+ Prine pour le fort) ; recettes chargées seulement si Mega Showdown est installé ;
  - groupe d'œuf : œuf + objet du groupe (os, éclat de prismarine, morue, nautile, œil d'araignée, plume, cuir, pétales roses, pousse, émeraude, éclat d'améthyste, boule de slime, Poudre Métal, Écaille Draco ; ×2 pour le fort) ;
  - EV : 2 baies EV de la stat (Grena, Alga, Qualot, Lonme, Resin, Tamato) + objet Pouvoir pour le fort ;
  - talent caché : baies Sailak, Pitaye, Abriko + Poké Ball (faible) / Ultra Ball (fort) ;
  - shiny : baies Frista et Lansat + Super Ball (faible) ; fort : + baie Enigma et Ultra Ball ;
  - Boss : baies Lichii et Lingan + Sombre Ball ; fort : + baie Micle.
- Staff : `/cptools leurre equiper <joueur> <leurre> [secondes restantes]`, `/cptools leurre infos <joueur>`.

Configuration `config/cobblepulse/lures.json` (format de la spécification) :
- `settings` : `require_accessory_slot` (true), `tick_interval` (20 ticks), `durations_seconds` (`weak` 300, `strong` 600), `empty_pendants`, `warn_seconds` (30).
- `lures.<clé>` (ex. `type_fire_weak`, `egg_group_dragon_strong`, `ev_spa_weak`, `hidden_ability_strong`, `shiny_weak`, `boss_strong`) : `enabled`, `duration_seconds` (facultatif, remplace la durée de la puissance), `allow_repair`, `multiplier` ou `bonus_chance` (talent caché). Rechargée par `/cptools reload` et envoyée aux joueurs.

### Éditeur de Pokémon (baguette, staff)
- Clic droit sur un Pokémon (sauvage ou sorti par un joueur) : ouvre l'éditeur.
- Pokémon de l'équipe ou du PC d'un joueur en ligne : `/cptools editer <joueur> <1-6>` ou `/cptools editer <joueur> pc <boîte> <emplacement>`.
- Onglets : **Général** (espèce, forme, niveau, chromatique, genre, nature, menthe, talent, surnom), **Statistiques** (IV, EV avec total / 510), **Capacités** (4 emplacements, liste des capacités apprenables ou de toutes), **Objets & divers** (objet tenu, Poké Ball, type Téra, bonheur, niveau Dynamax, Gigamax, échangeable). Boutons Soigner, Recharger, Appliquer.
- Le serveur re-vérifie tout (permission, valeurs, Pokémon retrouvé par son UUID) et refuse l'édition d'un Pokémon en combat. Chaque modification est écrite dans le journal du serveur.
- Pas de recette : `/cptools baguette [joueur]` ou onglet créatif.

## Commandes et permission
`/cptools` (alias `/cobblepulsetools`) et la baguette demandent `cobblepulse.tools.admin` (LuckPerms). Sans LuckPerms, ou si le nœud n'est défini nulle part, il faut être opérateur de niveau 2. Un refus explicite dans LuckPerms l'emporte.

| Commande | Rôle |
|---|---|
| `/cptools baguette [joueur]` | Donne l'Éditeur de Pokémon |
| `/cptools editer <joueur> <1-6>` | Édite un Pokémon de l'équipe |
| `/cptools editer <joueur> pc <boîte> <emplacement>` | Édite un Pokémon du PC |
| `/cptools leurre equiper <joueur> <leurre> [secondes]` | Place un leurre dans l'emplacement Leurre (l'ancien objet revient dans l'inventaire) |
| `/cptools leurre infos <joueur>` | Leurres actifs et temps restant |
| `/cptools reload` | Recharge `tools.json` et `lures.json` |

## Configuration (`config/cobblepulse/tools.json`)
- `movement_plate_speed` (0.6) : vitesse donnée par une plaque (≈ 6,5 blocs/s). Envoyée aux clients à la connexion et au `reload`.
- `movement_plate_centering` (0.3) : rappel vers le centre de la plaque.
- `admin_permission` (`cobblepulse.tools.admin`), `op_level_fallback` (2).
- `elevator_max_distance` (10) : distance maximale entre deux ascenseurs, en blocs (2 à 384). `elevator_sound` (true).
- `log_edits` (true), `allow_edit_in_battle` (false).

## Tests automatiques (GitHub Actions)
Vrai serveur Fabric avec Cobblemon 1.8.4 et LuckPerms : contenu, recettes au fer, loot, tags, physique des plaques sur de vraies entités, anti-boucle (pose et en jeu), édition complète d'un Pokémon sauvage et refus des valeurs invalides. Puis un vrai client connecté : poussée du joueur jusqu'à la Stick Plate, boucle arrêtée, orientation à la pose, pose refusée, éditeur ouvert par commande et par la baguette, captures. Résultats et jar sur la branche `ci-output`.
