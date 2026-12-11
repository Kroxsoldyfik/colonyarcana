# Colony Arcana

Erweiterung für MineColonies 1.1.1420 (Minecraft 1.21.1, NeoForge). Hängt nicht per Mixin in MineColonies ein.

## Gegenstände (im Zauberturm / Enchanter herstellbar, Rezepte unter `data/colonyarcana/crafterrecipes/enchanter/`)

- **Magische Werkstoffliste** (Stufe 3): Werkstoffliste + Enderauge + Echo-Splitter. Wie die normale Werkstoffliste mit einer
  Bauarbeiter-Hütte verknüpfen (Schleichen + Rechtsklick), zählt den Bestand aber über alle Lagerhäuser der Kolonie.
- **Lagerhausliste** (Stufe 2): Buch + Enderperle + 3 Lapislazuli. Rechtsklick öffnet eine durchsuchbare Liste aller Gegenstände.

## Befehle (`/colonyarcana ...`)

- `security`: Wächter und Sicherheitsfaktor der nächsten Kolonie, mit der Zahl der Wächter, die für Faktor 1,0 und 2,0 fehlen.
- `diagnose` / `diagnose all`: Bewohner mit möglichen Gründen, warum sie nicht arbeiten.
- `watch on|off`: Warnung im Chat, wenn ein Bewohner tagsüber etwa 5 Minuten untätig ist (standardmäßig an).
- `priorities essen|bauen|standard`: setzt die Abholpriorität nach Kategorie (Landwirtschaft / Essen / Bauen).
