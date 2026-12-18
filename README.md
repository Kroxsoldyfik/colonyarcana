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
  (Gegenstand / Bestand / Menge / Hinzufügen). Ausgewählte Gegenstände verschwinden aus der unteren Liste.
  Gezählt wird in **Plätzen**: Die Lieferung hat 9 Plätze, jeder angefangene Stapel belegt einen ganzen Platz (65 Steine = 2 Plätze,
  17 Enderperlen = 2 Plätze). Bereits belegte Plätze der Lieferung und offene Anforderungen werden abgezogen; wird mehr eingegeben,
  springt die Menge automatisch zurück.
  **Alles anfordern** liefert die Auswahl nach wenigen Sekunden in die Lieferung (es wird nur geliefert, was noch hineinpasst, der Rest
  verfällt) und leert die Auswahl. Schließt du die Liste ohne anzufordern, bleibt die Auswahl im Briefkasten gespeichert.
  Alle Oberflächen werden ohne Unschärfe-Effekt dargestellt.

## Bücher für Gebäude (Sockelsystem)

- **Wie man Bücher bekommt:** Der **Zauberer** (Enchanter) studiert alle paar Minuten ein Arbeitergebäude der Kolonie. Mit geringer Chance
  (12 %) entsteht dabei ein Buch, das zu diesem Gebäude passt, und landet im Lagerhaus. Die Stärke (I bis III) hängt von der Stufe des
  Zauberer-Gebäudes ab (Stufe 1-2: I, Stufe 3-4: II, Stufe 5: III). Ein Chat-Hinweis meldet jedes neue Buch.
- **Sockelbuch** (im Zauberturm ab Stufe 1: Buch + 3 Lapislazuli + Amethystscherbe): Rechtsklick in die Luft zeigt alle Arbeitergebäude der
  Kolonie mit Stufe und eingesetzten Büchern. Linksklick auf einen Platz setzt ein Buch aus dem Inventar ein, Rechtsklick nimmt es heraus.
  Plätze: Gebäudestufe 1 = 1 Platz, Stufe 3 = 2, Stufe 5 = 3. Einsetzen nur in 24 Blöcken Umkreis.
- **Magisches Sockelbuch** (im Zauberturm ab Stufe 4: Sockelbuch + 2 Enderaugen + 2 Echo-Splitter): wie das Sockelbuch, aber von überall in der Kolonie.
- **Effekte** (je Stufe I/II/III): Beständigkeit (Werkzeug repariert sich langsam, alle Arbeiter), Fülle (zusätzlicher Drop) und Schatzsuche
  (seltene Funde) für Holzfäller, Bergmann und Steinbrüche; Fleischreichtum, Nebenerzeugnisse, Zucht (kürzere Wartezeit), Wachstum und Zwillinge
  für Viehhöfe. Ein Effekt kann pro Gebäude nur einmal vorkommen.
- **Vorrang der Verzauberung:** Hat Werkzeug oder Waffe des Arbeiters Glück, Plünderung, Haltbarkeit oder Reparatur, setzt der ähnliche
  Effekt des Buchs aus. Die Wirkungen stapeln sich nie. Die Werte stehen in `EffectValues.java`.
- Wird ein Gebäude abgerissen, fallen seine Bücher heraus.
