# Vivis Drop Schutz (Fabric, Minecraft Java 26.2)

Client-Mod. Pro Item-ID (z. B. `minecraft:elytra`) einzeln einstellbar:

* **Drop-Schutz**: Drop-Taste (Q, Strg+Q, gehalten), Q über einem Inventar-Slot und Klick außerhalb des
  Fensters mit geschütztem Item am Cursor werden blockiert.
* **Interaktionsschutz**: Mit geschütztem Item in der Hand ist keine Interaktion mit Armor Stands möglich.

Alles andere (Verschieben, Shift-Klick, Stapeln, Truhen, Benutzen, Platzieren) bleibt unverändert.

Menü: Taste **K** (in den Steuerungs-Einstellungen unter „Vivis Drop Schutz“ änderbar).
Schloss-Symbol unten rechts im Slot: Gold = Drop-Schutz, Cyan = Interaktionsschutz, zweifarbig = beide.
Einstellungen: `config/vivis_dropschutz.json`.

## Bauen
1. **JDK 25** installieren (26.2 benötigt Java 25).
2. Versionen in `gradle.properties` mit https://fabricmc.net/develop/ (Minecraft 26.2) abgleichen.
3. Gradle-Wrapper mit Gradle 9.5.x erzeugen (`gradle wrapper --gradle-version 9.5.1`), dann `./gradlew build`.
4. Fertige Datei: `build/libs/vivis-drop-schutz-1.0.0.jar` nach `.minecraft/mods/` kopieren
   (zusammen mit Fabric Loader und Fabric API für 26.2).

## Hinweis zur Version 26.2
26.x ist unverschleiert und nutzt Mojang-Namen (nicht Yarn). Der Code wurde nicht kompiliert. Stellen, die bei
Fehlern zuerst zu prüfen sind: `GuiGraphicsExtractor` (`fill`, `text`, `item`, `itemDecorations`),
`client.gui.screen()` / `client.gui.setScreen(...)`, `KeyMapping.Category.register(...)` und die
Mixin-Signaturen (`LocalPlayer.drop(Z)Z`, `MultiPlayerGameMode.handleInventoryMouseClick`).

## Bekannte Einschränkungen
* Rein clientseitig: Aktionen, die der Server selbst auslöst, werden nicht verhindert. Es gibt keine Garantie
  auf Servern, auf denen andere Mods/Plugins Items verschieben oder droppen.
* Drops im Kreativ-Inventar (Creative-Slot-Paket) sind nicht abgedeckt.
* „Alle schützen / freigeben“ wirken auf die aktuell sichtbaren (gefilterten) Items und brauchen zwei Klicks.
* Das Schloss wird per Code gezeichnet, es gibt keine Textur-Dateien.
