# Colony Arcana

Magische Zusätze für MineColonies 1.1.1420 (Minecraft 1.21.1, NeoForge). Greift nicht per Mixin in MineColonies ein.
Alle Gegenstände werden im Zauberturm (Enchanter) hergestellt, die Rezepte stehen unter
`data/colonyarcana/crafterrecipes/enchanter/` und lassen sich dort ändern.

- **Magische Werkstoffliste** (Stufe 3): Werkstoffliste + Enderauge + Echo-Splitter. Wie die normale Werkstoffliste mit einer
  Bauarbeiter-Hütte verknüpft (Schleichen + Rechtsklick), zählt aber den Bestand aller Lagerhäuser.
- **Lagerhausliste** (Stufe 2): Buch + Enderperle + 3 Lapislazuli. Durchsuchbare Liste aller Gegenstände; ein Klick auf einen
  Eintrag markiert 60 Sekunden lang die Regale mit dem Gegenstand.
- **Rolle der Versammlung** (Stufe 3): Rolle der Wächterhilfe + Ziegenhorn + 2 Enderperlen. Teleportiert alle Wächter, deren
  Wachtürme mit dem Versammlungsbanner im Inventar verknüpft sind, zum Spieler. Nur innerhalb der Kolonie, die Rolle verbraucht sich.
  Vorher einmal per Schleichen + Rechtsklick auf ein Gebäude der Kolonie verknüpfen.

Diagnose, Schutz und Prioritäten stehen jetzt in der eigenen Mod Colony Overseer.

- **Magischer Briefkasten** (Werkbank): 4 Endertruhen (Ecken) + 4 Shulkerkisten (Kanten) + Lagerhausliste (Mitte).
  Eine Kiste im Shulker-Enderkisten-Stil, die in einer Kolonie stehen muss. Links **Einwurf** (3x3): Was dort liegt, wird nach
  wenigen Sekunden automatisch in die Lagerhäuser der Kolonie gelegt. Rechts **Lieferung** (3x3, nur entnehmen): Hier landen
  angeforderte Gegenstände. Unten stellst du die **Menge** ein und öffnest mit **Liste öffnen** die Liste aller Lagerhaus-Gegenstände;
  ein Klick auf einen Eintrag liefert die Menge in die Lieferung (nach wenigen Sekunden, höchstens 18 offene Anforderungen).
  Die Liste öffnet auch Schleichen + Rechtsklick auf die Kiste oder ein Rechtsklick mit der Lagerhausliste.
