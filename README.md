# Vanta Client
Fabric 1.21.11 client mod. Press **Right Shift** in game to open the ClickGUI (rebind in Controls).

## Get the jar
Push to GitHub, open the **Actions** tab, download the `vanta-client` artifact. Put the jar (not `-sources`) and Fabric API in `mods/`.
Locally: `gradle build` with Gradle 9.2.1 and JDK 21.

## Controls
Drag the header to move. Left-click a card to toggle, right-click to expand settings, scroll for more.

## Adding modules
    ModuleRegistry.register(new Module("Name", "What it does", Category.VISUALS)
        .add(new Setting.Toggle("Outline", true))
        .add(new Setting.Slider("Size", 1, 0.5, 3))
        .add(new Setting.Mode("Style", "Soft", "Sharp")));
Override `onEnable` / `onDisable` for behaviour. Colors are in `gui/Theme.java`.

Font: Poppins, SIL Open Font License (see assets/vanta/font/OFL.txt).

## Combat test modules
For testing your anti-cheat. They run in singleplayer / LAN worlds you host, and on servers listed in
`config/vanta-test-servers.txt` (created on first launch; restart after editing). Elsewhere they stay idle.
Block, item and food modules need the item in your hotbar. Enable one at a time for clean test results.
Velocity covers entity knockback, not explosion push.
