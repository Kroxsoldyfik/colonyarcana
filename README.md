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
  Sieht aus wie der Briefkasten von MineColonies, in Colony-Arcana-Farben (Modell und Textur von MineColonies, GPL-3, Farben angepasst).
  Muss in einer Kolonie stehen. Links **Einwurf** (3x3): Was dort liegt, wird nach wenigen Sekunden automatisch in die Lagerhäuser
  gelegt. Rechts **Lieferung** (3x3, nur entnehmen): Hier landen angeforderte Gegenstände.
  **Liste öffnen** (oder Schleichen + Rechtsklick, oder Rechtsklick mit der Lagerhausliste) öffnet die Anforderungsliste:
  oben die Auswahl (Gegenstand / Menge / Entfernen, die Menge lässt sich ändern), darunter Suche und Lagerbestand
  (Gegenstand / Bestand / Menge / Hinzufügen). Die Summe aller Mengen darf nie mehr sein als noch in die Lieferung passt
  (höchstens 576 minus Inhalt der Lieferung minus offene Anforderungen); wird mehr eingegeben, springt die Menge automatisch zurück.
  **Alles anfordern** liefert die Auswahl nach wenigen Sekunden in die Lieferung (es wird nur geliefert, was noch hineinpasst, der Rest
  verfällt) und leert die Auswahl. Schließt du die Liste ohne anzufordern, bleibt die Auswahl im Briefkasten gespeichert.
  Alle Oberflächen werden ohne Unschärfe-Effekt dargestellt.
