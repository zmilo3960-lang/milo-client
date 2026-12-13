# MILO CLIENT - Ultimate Edition (Minecraft 26.2, Fabric)

Status: Quellcode, noch NIE kompiliert oder im Spiel getestet.

## Bauen (Windows)
1. JDK 25 installieren (z. B. Microsoft Build of OpenJDK 25), JAVA_HOME setzen.
2. BUILD.bat doppelklicken (laedt beim ersten Mal Gradle und Minecraft).
3. JAR: build/libs/milo-client-1.0.0.jar

Alternativ: Ordnerinhalt in ein GitHub-Repository hochladen (inkl. .github),
Reiter "Actions" -> Lauf oeffnen -> Artefakt "milo-client" herunterladen.

## Installieren
1. Fabric Loader (ab 0.19.3) fuer 26.2 installieren.
2. Fabric API 0.161.1+26.2 und die MILO-JAR in den Ordner "mods" legen.

## Bedienung
Rechts-Shift: ClickGUI. Linksklick: Modul an/aus. Rechtsklick: nur Einstellungen.
Kategorie ziehen: verschieben, Rechtsklick darauf: einklappen. Tippen: Suche.
"Taste" anklicken und Taste druecken (Entf/Esc = keine). C = Zoom (an/aus).

## Nur im eigenen Einzelspieler (nicht auf Servern, nicht im LAN)
Aim Trainer, Fullbright, Tracers, Entity Visualizer, X-Ray, Block Finder,
Freecam, Creative Fly.
Keine Aimbots, kein Auto-Klick, keine Anti-Cheat-Umgehung, keine eigenen Pakete.

## Technische Hinweise
- X-Ray markiert Erze durch Waende (Suchradius), statt Bloecke unsichtbar zu machen.
- Freecam nutzt den Zuschauermodus. Falls das Spiel dabei abstuerzt: /gamemode survival
