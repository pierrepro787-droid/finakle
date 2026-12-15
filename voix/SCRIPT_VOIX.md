# Script de voix — Shine Roulettinette

Enregistre chaque phrase, puis convertis-la en `.ogg` mono et dépose-la dans
`src/main/resources/assets/shine_roulettinette/sounds/voice/` avec **exactement** le nom indiqué.
Aucune voix n'est fournie : ces événements restent silencieux. Pour en activer une, ajoute le .ogg puis, dans `sounds.json`, remplace `"sounds": []` de l'événement `voice_<nom>` par `[{"name": "shine_roulettinette:voice/<nom>", "stream": false}]`.

| Fichier | Quand | Phrase suggérée |
|---|---|---|
| `start.ogg` | /shine start | « C'est parti ! Bienvenue dans Shine Roulettinette ! » |
| `countdown.ogg` | début du 3-2-1 | « Nouvelle contrainte dans… trois, deux, un ! » (~3 s) |
| `select.ogg` | la roue démarre | « La roue tourne… qui sera la prochaine victime ? » |
| `level_1.ogg` | contrainte facile | réaction détendue |
| `level_2.ogg` | contrainte modérée | « Ça se corse… » |
| `level_3.ogg` | contrainte difficile | « Aïe, ça va piquer ! » |
| `level_4.ogg` | contrainte extrême | « Oh non, pas celle-là ! » |
| `level_5.ogg` | chaos | « C'EST LE CHAOS TOTAL ! » |
| `pause.ogg` | /shine stop | « Partie en pause. » |
| `exhausted.ogg` | plus de contraintes | « La roulette est épuisée ! » |

## Conversion (ffmpeg)

```bash
ffmpeg -i mon_enregistrement.wav -ac 1 -ar 44100 -c:a libvorbis -q:a 5 start.ogg
```

Mono obligatoire pour un rendu correct dans Minecraft. Garde chaque fichier court (moins de 5 s).
