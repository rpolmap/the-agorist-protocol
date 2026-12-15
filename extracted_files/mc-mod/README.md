# The Agorist Protocol — Minecraft Fabric Mod (1.21.1)

This package completes and integrates **The Agorist Protocol** (`mc-mod/`) for **Minecraft Java 1.21.1** with **Fabric Loader 0.16.14+** and **Fabric API**, alongside bundled JSON game data, a standalone smoke test, and a GitHub Actions build workflow.

## Controls
- **WASD / Arrow Keys**: Move in the 2038 counter-economics map (`AgoristWorldScreen`)
- **Left Shift**: Run
- **E / Enter / Space**: Talk to nearby contacts (`Vex`, `Mara`, `Ada`, `Ivo`, `Sol`) or select dialogue choices
- **M / Tab**: Open Field Menu (Contracts, Market, Journal, Inventory, Factions, Business, Map)
- **J**: Open Quest & Campaign Journal
- **I**: Open Inventory & Crafting
- **O**: Toggle the 2D Agorist World Screen
- **T**: Toggle top-down camera pitch override (`CameraMixin`)
- **H**: Toggle the Counter-Economics brief panel

## Building
```bash
cd mc-mod
gradle --no-daemon clean build
```
Output JARs are written to `mc-mod/build/libs/`.
