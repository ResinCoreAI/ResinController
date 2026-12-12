# Resin Controller plan

Resin Controller lets you play Minecraft Java Edition with a gamepad. It is written from scratch by
Puirkle and licensed AGPL-3.0-only. Goal: one codebase and one Gradle build for every loader
(Fabric, Quilt, Forge, NeoForge), from the oldest Minecraft version each supports up to the newest.

## Ground rules

- **Clean room.** No source, jar or decompiled output of any other controller mod (Controlify,
  Controllable, MidnightControls, or the older ResinCoreAI/ResinController fork of them) is opened,
  read or copied. The only inputs are public documentation and APIs:
  - the GLFW gamepad API and its SDL_GameControllerDB-based mappings,
  - LWJGL's GLFW bindings (and, for rumble on Windows, the documented XInput API),
  - the loaders' own documentation (Fabric, Quilt, Forge, NeoForge),
  - Minecraft itself through the official Mojang mappings and Parchment names.
- **One contributor.** Every commit is authored and committed as
  `Puirkle <100525881+Puirkle@users.noreply.github.com>`, without trailers.
- **License.** AGPL-3.0-only. Every source file starts with
  `SPDX-License-Identifier: AGPL-3.0-only` and `Copyright (C) 2026 Puirkle`.
- **Mod id** `resincontroller` (chosen by the owner, the same id the old fork used), display name Resin Controller.
- **Release files** keep the name the ResinCraft launcher already understands:
  `ResinController-<mod version>-<loader>-<every Minecraft version it runs on>.jar`, for example
  `ResinController-0.1.0-fabric-1.21-1.21.1.jar`. The launcher reads each Minecraft version in the
  name as an exact match, so a jar lists every version it supports, not a range.
- **No extra libraries for players.** The mod needs nothing else installed: no Fabric API, no
  config library, no framework mod. Optional integrations (Mod Menu) are compile-only.

## Architecture

```
core/                     Java 8, no dependencies. Everything that doesn't know Minecraft:
                          gamepad model, deadzones and curves, actions and bindings, config,
                          controller-type detection, virtual cursor, snap navigation,
                          on-screen keyboard, button glyphs (drawn in code), rumble effects.
backend-glfw/             Java 8 against LWJGL 3 (compile-only; the game provides it at runtime).
                          Reads gamepads through glfwGetGamepadState, identifies them from the
                          GLFW/SDL GUID, rumbles XInput pads through the documented Windows API.
backend-sdl/              Java 8 against LWJGL 3.4's SDL3 bindings, for Minecraft 26.3+, which
                          ships SDL instead of GLFW. Opens pads with SDL_OpenGamepad and rumbles
                          every pad SDL can (SDL_RumbleGamepad), not only XInput ones.
mc/<version>/common/      Minecraft code for one era, Mojang names, no loader API: mixins and
                          the gameplay, screen, keyboard, HUD and settings-screen layers.
mc/<version>/<loader>/    Thin layer: entrypoint, metadata, config-screen hook, packaging.
```

The loader layers compile `core`, `backend-glfw` and `common` sources straight into one jar, so
there is no jar-in-jar and nothing to resolve at runtime. `core` and `backend-glfw` also build as
their own Java 8 modules, which keeps them honest (no Minecraft or newer-Java leaks) and runs the
unit tests.

How a frame works (every version):
1. Poll: the backend fills a `GamepadState` (15 buttons, 6 axes) for the active pad.
2. Map: the binding table turns buttons into actions for the current context
   (game, screen, on-screen keyboard), with edge detection, hold timing and repeat.
3. Apply, in game: left stick into the movement input, right stick into the camera, actions into
   Minecraft's own key mappings (so other mods' key mappings can be bound as well).
4. Apply, in screens: a virtual cursor sent through Minecraft's mouse handler (so every screen,
   modded ones included, works), D-pad snapping to slots, buttons and list rows, tab switching,
   scrolling, and the on-screen keyboard for text fields.
5. Draw: cursor, button-hint bar and keyboard on top of the screen; glyphs match the pad type.

### Input sources by era

| Minecraft | LWJGL | Gamepad backend |
|-----------|-------|-----------------|
| 26.3 and newer | LWJGL 3.4 (SDL3, no GLFW) | `backend-sdl` (rumble built in) |
| 1.13 - 26.2 | LWJGL 3 (GLFW 3.3+) | `backend-glfw` |
| 1.7.10 - 1.12.2 | LWJGL 2 | `backend-lwjgl2` (phase 3): LWJGL 2's own `Controllers` API, or a relocated private copy of LWJGL 3 GLFW if that turns out cleaner |

GLFW has no rumble API, so rumble is a separate backend: XInput on Windows (phase 1),
evdev force feedback on Linux and the DualShock/DualSense HID reports (phase 2).

### Version eras

Mixins only touch a handful of stable places (movement input, mouse handler, key mappings,
screen rendering, client tick), so few eras are needed:

| Era | Versions | Why it is its own family |
|-----|----------|--------------------------|
| C1 | 1.7.10 - 1.12.2 | LWJGL 2, `GuiScreen`, legacy Forge |
| C2 | 1.13 - 1.15.2 | LWJGL 3, pre-`PoseStack` screens |
| C3 | 1.16 - 1.19.4 | `PoseStack` screens |
| C4 | 1.20 - 1.21.1 | `GuiGraphics` |
| C5 | 1.21.2 - 1.21.11 | input record changes, new GUI render state |
| C6 | 26.1 and newer | unobfuscated Minecraft |

Small differences inside an era are handled per version folder; if they stay small, a comment
preprocessor (`//? if >=1.21.3`) can fold folders together later.

### Loader coverage target

| Loader | Oldest | Newest | Notes |
|--------|--------|--------|-------|
| Fabric | 1.14 | newest | the Fabric jar also runs on Quilt |
| Quilt | 1.18.2 | newest | via the Fabric jar, tested separately |
| NeoForge | 1.20.2 | newest | 1.20.1 "NeoForge" uses the Forge jar |
| Forge (modern) | 1.13 | newest Forge | |
| Forge (legacy) | 1.7.10 | 1.12.2 | phase 3 |

## Features

- **Play**: analog movement, camera with sensitivity and response curve, invert, stick swap,
  attack/use on the triggers, jump, sneak, sprint, hotbar on the bumpers, inventory, drop,
  swap hands, pick block, perspective, chat, player list, pause.
- **Screens**: virtual cursor with acceleration, D-pad snapping to slots, buttons and list rows,
  click, right-click (split stack), quick move (shift-click), back, tab switching (creative tabs and
  tab bars), scrolling with the right stick, hint bar with the pad's glyphs.
- **On-screen keyboard**: opens for chat, signs, books and focused text fields; letters, numbers,
  symbols, shift, space, backspace, enter, tab (command completion), caret movement. Layouts for
  English, Thai (Kedmanee), Russian, German (QWERTZ) and French (AZERTY), in `core/ui/KeyboardLayout`.
  It opens in the Windows input language (`GetKeyboardLayout` from user32 through Minecraft's own LWJGL,
  `core/ui/SystemKeyboard`) and follows Win+Space while open; LT cycles through the installed input
  languages; settings can fix one language. Thai labels are drawn 1.5x (the game's font draws Thai small),
  and each key shows its shifted character small in the corner.
- **Menu navigation**: the D-pad and left stick jump between widgets (focus mode, the default) or move a
  pointer (pointer mode, in settings). Moving keeps the column (or row) you came from, so up then down
  returns to the same button (`Snap.Lane`); left and right never jump to a wide button above or below.
- **In-game guide**: what the buttons do right now while playing with the controller, changing with
  what the player looks at and holds (break, place, eat, drink, aim, block, swim up...). Split over two
  panels like the controller's hands (left trigger, bumper, stick and D-pad on the left, the rest on the
  right, icons on the outer edge), or all on one side. Settings (Controller -> Playing -> Guide layout):
  on/off, layout, size 50-200 %, background opacity, button names on/off, hide when idle. The layout
  screen shows the guide where it will be: drag a side with the mouse and scroll to resize, or pick a
  side with LB/RB and move it with the right stick. Positions are stored as fractions of the free room
  (`GuideLayout.place/frac`), so they survive window and GUI-scale changes. Hooked after the HUD
  (`Gui.render`; `Hud.extractRenderState` since 26.2).
- **Sneak and sprint: Hold or Toggle** (Playing page). Toggle latches the key until the next press,
  keeps it through screens, and lets go when the mouse or keyboard takes over; the guide then says
  "Stand up" / "Walk".
- **Controller... in the game's Options**: `OptionsScreenMixin` wraps the grid of option screens (the
  one `HeaderAndFooterLayout.addToContents` call in `init`) in a column with a centred 150-wide
  button under it, so it gets a row of its own and the layout still places everything. Same on every
  version; 26.1-26.2 build the screen with an extra `inWorld` flag. The pause menu keeps its corner button.
- **Quick craft** through the game's own recipe book, so it works on servers too: LT in the
  inventory, crafting table or furnace opens the book with "craftable only" switched on and the
  selection on the first recipe. The D-pad reaches recipes, page arrows, tabs and the filter; A places
  a recipe, Y (quick move) places it as a full stack and moves the result into the inventory
  (`RecipeBooks`, accessors on `RecipeBookComponent`/`RecipeBookPage`). The filter and page arrows
  are `StateSwitchingButton` up to 1.21.10 and `CycleButton`/`ImageButton` from 1.21.11; 1.21.1 finds
  the book through `RecipeUpdateListener`, later versions through `AbstractRecipeBookScreen`; 26.x
  sends the click as `ContainerInput` through `handleContainerInput`.
- **Quick move** (shift-click) works on every version: up to 1.21.8 container screens read the
  physical shift key through `InputConstants.isKeyDown`, so a mixin there reports shift as held while
  the controller sends a quick-move click; from 1.21.9 shift travels in the click's modifiers.
- **Rumble**: on damage, scaled by how much health was lost; strength setting.
- **Hint bar**: the current screen's buttons with the pad's glyphs, shown whenever a controller is
  connected, even while the mouse is in use.
- **Rebinding**: every action in every context can be moved to any button or trigger, in game, with
  the controller itself; conflicts are shown.
- **Glyphs**: Xbox, PlayStation, Nintendo and generic styles, detected from the pad (vendor id in
  the GUID) or chosen in settings. Drawn in code, so there are no image assets to license. Stick
  presses (LS/RS) are drawn as a thumbstick seen from above, with L or R on the cap.
- **Settings screen**: from Mod Menu (Fabric), the mods list (NeoForge/Forge), or the
  **Controller** button in the pause menu's corner.
- **Text without Fabric API**: Fabric Loader alone doesn't load mods' language files, so the English
  file is also read from the jar and used as the fallback; resource-pack translations still win.
- **Look**: one shared theme (`core/ui/Theme`): flat, neutral dark panels with 2-px rounded corners,
  a soft shadow and a single soft-blue accent. The on-screen keyboard has rounded keys, a highlight
  that slides to the selected key and a help row with the pad's own glyphs; the settings screen opens
  with a controller card (status dot, pad name and layout, live sticks, triggers and face buttons) and
  groups options under "Playing" and "Menus"; the hint pill moves to the top right when it would
  cover a widget.
- **Controller mode**: switches on with the first stick or button input, off again as soon as the
  mouse or keyboard is used; connect/disconnect toasts.

## Phases

### Phase 1 - core + first targets (this milestone)
- [x] Fresh repository, AGPL license, plan, single Gradle build.
- [x] Core: gamepad model, deadzones, bindings, config, controller types, snap navigation,
      cursor, on-screen keyboard, glyphs, rumble effects; unit tests.
- [x] GLFW backend, XInput rumble.
- [x] Minecraft 1.21.1 common layer (era C4): gameplay, screens, keyboard, hints, settings and
      rebinding screens.
- [x] Fabric and NeoForge 1.21.1 layers.
- [x] Tested in a real muted 1.21.1 game (Fabric and NeoForge) with a scripted virtual pad:
      22 of 22 checks pass on both.
- [ ] Tested with a physical controller (none on the dev PC).

### Phase 2 - widen the range of versions
1. Forge 1.21.1 and a Quilt check of the Fabric jar.
   - [x] Forge 1.21.1 layer (Architectury Loom, Forge 52): the jar builds.
   - [x] Forge 1.21.1 tested in a game: the Forge dev runtime doesn't start under Architectury Loom
         (duplicate `net.minecraftforge.forge` module, then a hang in Forge's tool step), so the built
         jar was run in a normal Forge 52.1.20 install (official installer, `--installClient`) with
         the test flag: 24 of 24 checks. Forge needs a `pack.mcmeta` in the jar (NeoForge doesn't).
   - [x] Quilt: the 1.21.1 Fabric jar runs on Quilt Loader 0.30.2, 22 of 22 checks pass.
2. Era C5 and C6 (1.21.2 up to the newest 26.x) for Fabric and NeoForge, Forge where it exists.
   - [x] 1.21.4 Fabric and NeoForge: 22 of 22 checks pass on both. Changes from 1.21.1:
         `ClientInput` with the `Input` key record, `getToastManager()`, `blit` with a render type,
         `NativeImage.setPixel` in ARGB. The jar is named for 1.21.4 only until 1.21.2/1.21.3 are tested.
   - [x] 1.21.5 (Fabric, NeoForge), 1.21.6 - 1.21.8 (layer `1.21.8`, Fabric also run on 1.21.6),
         1.21.9 - 1.21.10 (layer `1.21.10`), 1.21.11, 26.1 (Java 25, unobfuscated, plain Loom),
         26.2 (`mc.gui` accessors): 24 of 24 checks on Fabric and NeoForge.
   - [x] 26.3: SDL3 instead of GLFW, new `backend-sdl`; renderer moved to `com.mojang.renderpearl`;
         `MouseHandler.onMove` carries relative motion; key constants are SDL scancodes
         (`InputConstants`). 24 of 24 checks on Fabric and NeoForge.
   - [x] Controller-first menus, in-game guide, keyboard languages and Tab (2026-12-06): every layer,
         29 of 29 checks on Fabric and NeoForge (1.21.1 - 26.3) and Forge 1.21.1. Version notes:
         before 1.21.6 there is no `nextStratum`, so overlays flush and lift with the pose's z; before
         1.21.9 the debug screen is `getDebugOverlay().showDebugScreen()`, in 1.21.9-1.21.10
         `debugEntries.isF3Visible()`; 1.21.1 has `UseAnim`; before 1.21.11 `CycleButton.builder`
         takes the initial value through `withInitialValue`; 26.2 moved "hide HUD" to `gui.hud.isHidden()`.
   - [x] Guide layout screen, sneak/sprint toggles, quick craft and the Options button (2026-12-06):
         every layer, 36 of 36 checks.
   - [x] 1.21.2 - 1.21.3 (layer `1.21.3`, a copy of `1.21.4` with no code changes): Fabric 38 of 38
         on 1.21.3 and on 1.21.2 (`-Presincontroller.mc.1.21.3=1.21.2`), NeoForge 21.3 38 of 38. The
         NeoForge jar also lists 1.21.2 (NeoForge 21.2 only had betas; not run there).
   - [x] Forge jars for 1.21.3, 1.21.4, 1.21.5, 1.21.6-1.21.8, 1.21.9-1.21.10 and 1.21.11, copies of the
         1.21.1 Forge layer (Architectury Loom). Forge never released 1.21.2. The entrypoint only
         registers the config screen through `FMLJavaModLoadingContext.registerExtensionPoint`, which
         Forge 56+ (new event bus) kept, so it is the same on every version. Compile-only (see 1.).
         From 1.21.9 `pack.mcmeta` uses `min_format`/`max_format` instead of `pack_format`.
3. Era C4 back to 1.20, era C3 (1.16 - 1.19.4), era C2 (1.13 - 1.15.2), Fabric and Forge.
   - [x] 1.20 - 1.20.6 (layers `1.20.6` for 1.20.5-1.20.6, `1.20.4` for 1.20.3-1.20.4, `1.20.2`, `1.20.1` for
         1.20-1.20.1): Fabric 38 of 38 checks on 1.20.6, 1.20.4, 1.20.2 and 1.20.1. Java 21 for 1.20.5+, 17 below.
         NeoForge 1.20.2-1.20.6 build with Architectury Loom (`loom.platform=neoforge`), because ModDevGradle only
         supports NeoForge 21+; NeoForge 20.2-20.4 read `META-INF/mods.toml` (20.2 knows only `mandatory`, 20.3/20.4
         both keys), 20.5+ `neoforge.mods.toml`; before 20.5 the config screen is `ConfigScreenHandler`. NeoForge 1.20.1
         players use the Forge jar (range `[46,48)`). Version notes: before 1.21 `Gui.render` takes a float and
         `ResourceLocation` is built with `new`; 1.20.6 and older keep OptionsScreen in `screens/`; before 1.20.5 the
         Options screen is one grid (no `HeaderAndFooterLayout`), so the Controller button replaces its 26-high
         spacer row; before 1.20.5 list scroll bars sit at a fixed x (moved right of the bindings rows); before 1.20.3
         toast ids are the `SystemToastIds` enum (the narrator slot, 5 s) and lists are not widgets (edges in `y0`/`y1`,
         constructor takes top and bottom); 1.20.1 has no `getDebugOverlay()` (`options.renderDebug`), screens draw their
         own background, and `mouseScrolled` has one amount. Forge jars carry extra methods (`getTop()` on lists), so
         check vanilla names against the Fabric build.
   - [x] 1.19.4, 1.19.2, 1.18.2, 1.16.5 (era C3, one layer each, jars named for that version only): Fabric 38 of 38
         checks on 1.19.4 and 37 of 37 on 1.19.2, 1.18.2 and 1.16.5 (no world creation tabs before 1.19.4); Forge 45,
         43, 40 and 36 build. Before 1.20 drawing goes through `Gfx` (pose stack + `GuiComponent`/font). Forge before
         1.20.5 (and NeoForge 20.2-20.4) draws the HUD with its own ForgeGui/ForgeIngameGui/ExtendedGui, which never
         calls `Gui.render`, so the guide is drawn from `RenderGuiEvent.Post` (`RenderGameOverlayEvent.Post`, type ALL,
         on Forge 36/40). 1.16.5 runs on Java 8 (JDK 8 toolchain, mixins at `JAVA_8`) with LWJGL 3.2.2, Gson 2.8.0 and no
         `Slot.getContainerSlot`; its dev run greys out Multiplayer and Realms (no signed-in account).
4. Build matrix: one entry per (loader, version list) in `versions.json`, one jar each, named as above.
5. Depth: Linux and PlayStation rumble, updated SDL mappings shipped with the mod, radial menu for
   less used actions, gyro aiming (DualSense/Switch Pro through SDL where the game ships it),
   split-screen-free multiple-pad selection, per-server binding profiles.

### Phase 3 - legacy versions (1.7.10 - 1.12.2)
- Done for 1.12.2 and 1.8.9 (Forge and Legacy Fabric): `backend-lwjgl2` (XInput through the game's JNA on
  Windows, with rumble; LWJGL 2 `Controllers`/JInput elsewhere) and `mc/<ver>/{common,forge,fabric}`, MCP names.
- They build in the nested Gradle build `legacy/` (own wrapper, Gradle 8.11 with Unimined 1.4.1; Unimined 2.x
  cannot remap 1.8.9/1.12.2 on Gradle 9): `cd legacy; ./gradlew build` writes
  `mc/<ver>/<loader>/build/libs/ResinController-<version>-<loader>-<ver>.jar`. The root build doesn't include it.
- No Mixin on legacy Forge (players need no extra mods): Forge events plus reflection (MCP name, then SRG name)
  behind `Access`; Legacy Fabric replaces `Access` with mixin accessors and hooks through mixins.
- Left: 1.7.10, the in-game guide and quick craft on these versions.
- `core` is Java 8, so it is reused unchanged.

### Phase 4 - old community loaders
Legacy Fabric and Ornithe for the versions Fabric itself doesn't reach.

## Testing

- `./gradlew :core:test` runs the core tests (bindings, snapping, keyboard, curves, glyphs).
  The glyph test writes `core/build/glyphs.png` so the icons can be looked at.
- `./gradlew :mc-1.21.1-fabric:runClient -Presincontroller.test=true` (or `:mc-1.21.1-neoforge:runClient`)
  runs the hands-free smoke test (36 checks): hidden window, sound off, a scripted virtual pad creates a superflat world,
  walks, looks, jumps, scrolls the hotbar, opens the inventory, snaps to slots, switches creative
  tabs, types in chat with the on-screen keyboard, checks the Controller... button in Options, opens the settings, guide layout and rebinding screens,
  toggles sneak, quick-crafts oak planks from the recipe book, then quits. Every check logs PASS/FAIL; screenshots land in `run/screenshots/resincontroller-*.png`.
  The run folders need an `options.txt` with `soundCategory_master:0.0`, `pauseOnLostFocus:false`
  and `onboardAccessibility:false` (sound off, no pause, no first-launch screen).
- NeoForge dev runs fail when the project path contains `!` (it is the jar-URL separator), as
  `D:\!CodingD` does: map the folder to a drive letter first (`subst R: <repo>`, run from `R:\`,
  `subst R: /D` afterwards). NeoForge test runs also need `run/config/fml.toml` with
  `earlyWindowControl = false` so the window can stay hidden.
- Quilt: `./gradlew :mc-1.21.1-fabric:runClient -Presincontroller.test=true -Presincontroller.quilt=true`
  runs the same test on Quilt Loader (run folder `run-quilt`). Loom doesn't read Quilt's installer file,
  so the build lists Quilt's libraries and passes Quilt's own `loader.*` dev properties itself.
- Legacy (in `legacy/`): `./gradlew :mc-1.8.9-forge:runClient -Presincontroller.test` (also `mc-1.8.9-fabric`,
  `mc-1.12.2-forge`, `mc-1.12.2-fabric`) runs the same kind of test (31 checks). A dev-only Java agent hides the
  LWJGL 2 window as soon as it is created; legacy Forge takes several minutes to start.
- The test world is superflat, so the walk check needs both distance walked and full stick input.
- `-Presincontroller.mc.<layer>=<version>` runs one layer against another version of its range
  (for example `-Presincontroller.mc.1.21.8=1.21.6`).
- NeoForge 26.x (FML 11) resolves the real path, so `subst` no longer hides the `!`: run those from a
  copy of the repository on a path without `!`.

## Open questions

- **Release version and repository**: the new history replaces ResinCoreAI/ResinController only
  when the owner says so. Version numbers must not look like Minecraft versions to the launcher
  (`0.1.0`, `2.0.0` are fine; `1.20.0` is not).
- **Launcher**: once this mod is released, ResinCraft's `resinNeeds()` no longer has to add Fabric
  API or Framework for Resin Controller builds.
