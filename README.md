# Velix Menu (Fabric 1.21.11)

Client-side Fabric mod: custom main menu, quick offline account switcher, screenshot gallery, skin screen, ClickGUI (HUD modules, zoom) and performance tools for low-end PCs. Vietnamese and English UI.

## Build the jar with GitHub
1. GitHub -> New repository -> Create.
2. Add file -> Upload files. Upload the WHOLE contents of the `velix-menu` folder (including `src` and `.github`). Commit.
3. Actions tab -> wait for the green run -> open it -> Artifacts -> download `velix-client-jar`.
4. Unzip it, put `velix-menu-0.3.2.jar` into your `mods` folder together with Fabric API.

## Performance (ClickGUI: Right Shift -> "Performance" column)
- **Low-end PC**: turns on everything below at once. Turning it off restores the player's old settings (stored in `config/velix-perf.txt`).
- **Light graphics**: minimal particles, clouds off, entity shadows off, ambient occlusion off, biome blend 0, solid leaves, vignette off, weather radius 3, menu background blur off.
- **Short view distance**: render distance 6, simulation distance 5, entity distance 50%.
- **VSync off**.
- **Auto lower quality**: in game, 5 seconds under 28 FPS lowers render distance by 1 (minimum 4); 20 seconds over 75 FPS raises it again, never above what the player set.
- **Static menu background**: does not load the video background (saves about 13 MB of RAM and the decoding CPU in menus).
- **Clean RAM** button: frees the menu background frames and triggers a Java GC, then shows RAM before/after under the button. It does NOT raise FPS (Java collects garbage on its own); it just reclaims spare memory. Enable the **RAM** HUD module (Info group) to watch usage.

For the biggest FPS gains also install Sodium, Lithium, FerriteCore, ModernFix, Entity Culling and ImmediatelyFast (check Modrinth for 1.21.11 builds). Ship them as a `.mrpack` modpack instead of bundling their jars inside Velix (licensing).

Launcher JVM args for an 8 GB PC: `-Xms2G -Xmx3G -XX:+UseG1GC -XX:MaxGCPauseMillis=50`.

## Languages
The UI follows the game language (Vietnamese -> Vietnamese, anything else -> English). To force one: Right Shift -> bottom **Language** button cycles Auto / Vietnamese / English (`config/velix-lang.txt`). To edit translations see `Lang.java` (`VI_EN`, `EN_VI`).

## Logo
Put your logo at `src/main/resources/assets/velix/textures/gui/logo.png` (otherwise the text VELIX CLIENT is shown).
