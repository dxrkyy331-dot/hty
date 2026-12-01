# Lumen ClickGUI — Fabric 1.21.4

A premium, fully animated ClickGUI and HUD editor for **Minecraft Java 1.21.4**, **Fabric**, **Java 21**.

![preview](docs/preview/combat.png)

> Screenshots in `docs/preview` come from an offscreen preview renderer that runs the mod's real GUI code
> through a software rasteriser. In-game output uses Minecraft's own text renderer, so glyph placement can differ
> by a pixel or so.

## Build status (please read)

This project was written in a sandbox **without network access to Fabric's Maven or Mojang's servers**, so the
Loom build (which downloads Minecraft and the mappings) **could not be run there, and no JAR was produced**.
What was verified instead:

* All 7,000+ lines of Java compile with **zero errors** against stand-in classes that mirror the
  Minecraft 1.21.4 Yarn / Fabric API signatures used.
* Every rendering and GUI signature that matters (`DrawContext`, `BufferBuilder.endNullable`, `Tessellator.begin`,
  `BufferRenderer.drawWithGlobalProgram`, `RenderSystem.setShader(ShaderProgramKey)`, `ShaderProgramKeys.POSITION_COLOR`,
  `RenderSystem.enableScissor`, `MinecraftClient`, `Screen`, `LivingEntity`, `Session`, `HudRenderCallback`) was
  checked against the official yarn `1.21.4+build.8` and Fabric API `0.119.4+1.21.4` javadocs.
* Dependency versions were confirmed to exist on maven.fabricmc.net.
* The GUI was executed end to end (opening, categories, search, settings sheet, colour picker, dropdowns,
  dialogs, notifications, HUD editor) in the preview renderer without exceptions, at about 50 draw calls per frame.

Run the build below once on your machine. If anything fails, the error will point at a single API call.

## Build the JAR

Requirements: **JDK 21** (e.g. Temurin 21) and an internet connection.

```bash
# Windows
gradlew.bat build
# macOS / Linux
./gradlew build
```

The mod JAR is written to **`build/libs/lumen-clickgui-1.0.0.jar`** (the `-sources.jar` next to it is not needed).

IntelliJ IDEA: *File → Open* the folder, let Gradle import, then run the `build` task, or the
generated *Minecraft Client* run configuration (`./gradlew runClient`) to test straight from the IDE.

## Install

1. Install **Fabric Loader** (0.16.9 or newer) for Minecraft **1.21.4** — https://fabricmc.net/use/
2. Put **Fabric API** for 1.21.4 (`fabric-api-0.119.4+1.21.4.jar` or newer 1.21.4 build) into `.minecraft/mods`.
3. Put `lumen-clickgui-1.0.0.jar` into `.minecraft/mods`.
4. Launch the *fabric-loader-1.21.4* profile.

## Controls

| Action | Default |
|---|---|
| Open / close ClickGUI | **Right Shift** (rebindable in *Options → Controls → Lumen*) |
| Open HUD editor | Sidebar → *HUD Editor*, Settings page button, or bind it in Controls |
| Search | Just start typing, or **Ctrl+F** |
| Toggle module | Click the card |
| Module settings | Right-click the card or the sliders button |
| Bind a key | Click the key chip, press a key (Esc cancels, Backspace clears, right-click clears) |
| Move window | Drag the top bar or the logo area |
| HUD editor | Drag to move, drag the corner dot to resize, scroll over an element to scale, Shift disables snapping, arrow keys nudge, Tab hides panels, Del hides element |

## Features

* **Window** — rounded, gradient background, soft shadow, accent light, sidebar + top bar + scrollable content,
  draggable, remembers position and category.
* **Sidebar** — vector category icons, animated active pill that stretches while travelling, hover highlights,
  enabled-module badges, HUD editor entry, user card.
* **Module cards** — icon tile, name, description (auto-ellipsised with tooltip), animated switch, keybind chip,
  settings button, hover lift, press feedback, accent glow when enabled, staggered entrance, smooth reflow.
* **Settings sheet** — slides in from the right; toggles, sliders, dropdowns, text inputs, colour pickers
  (saturation/value square, hue, alpha, R/G/B sliders, HEX input, chroma), keybind editor, reset with confirmation.
  Dependent settings collapse smoothly.
* **Search** — instant, ranked (name prefix → name → category → description), matched text highlighted,
  category chips on results, animated field with clear button.
* **Themes** — 7 presets (Midnight, Obsidian, Aurora, Sakura, Ember, Arctic, Mono) with live previews; every colour
  editable; font (Inter, Montserrat, DM Sans, Minecraft), GUI scale, transparency, corner radius, animation speed,
  gradients, glow, shadows and background dim. Changes apply instantly and colours cross-fade.
* **HUD editor** — draggable/resizable elements with snapping guides, element list with toggles, inspector with
  per-element colour/font/background settings, save/load/delete named layouts, reset.
* **HUD modules** — Watermark, Module List, Keystrokes (with CPS), FPS, Coordinates (+ Nether/Overworld),
  Speed, Direction compass, Clock, Day Counter, Memory, Session Timer, Armor Status, Target HUD, Combo Counter,
  Reach Display. Plus Toggle Sprint and Notifications.
* **Notifications** — animated toasts with progress bar, in the GUI and in game.

All modules are client-side quality-of-life/information features. The module system makes it easy to add your own
(extend `Module` or `HudModule` and register it in `ModuleManager.init()`).

## Architecture

```
dev.lumen
├── LumenClient              entrypoint: keybinds, tick, HUD and attack hooks
├── anim/                    AnimationManager (frame clock), Animation (smoothing), Tween, Easing
├── render/                  CustomRenderer (batched AA vector renderer), FontManager, IconManager
├── theme/                   ThemeManager (settings + animated live palette), Theme presets
├── setting/                 Boolean/Number/Mode/Text/Color/Keybind settings with JSON
├── module/                  Module, Category, ModuleManager, impl/*
├── hud/                     HudModule, HudManager, HudEditorScreen
├── gui/                     ClickGuiScreen, MainWindow, Sidebar, TopBar, ModuleCard, SettingsPanel,
│   │                        AppearancePage, ConfirmDialog, UI (focus/tooltips), Widgets
│   └── component/           TextField, ToggleRow, Slider, Dropdown, TextInput, ColorPicker, Keybind, Button…
├── notify/                  NotificationManager
└── config/                  ConfigurationManager (atomic JSON in .minecraft/config/lumen)
```

**Rendering.** `CustomRenderer` tessellates every shape on the CPU into one shared `POSITION_COLOR` triangle batch
(`Tessellator` → `BufferBuilder` → `BufferRenderer.drawWithGlobalProgram`). The batch is flushed only when text must
go on top, when the clip changes, or at frame end, giving about 50 draw calls for the whole window. Rounded rectangles are
built from vertical slices (exact vertical/horizontal gradients) with a one-physical-pixel feather ring for
anti-aliasing; the same contour code produces borders, glows and two-band soft shadows. Clipping uses GL scissor
mapped through the GUI transform. All scratch buffers are preallocated and strings shown every frame are cached,
so frames allocate nothing in steady state.

**Typography.** Inter, Montserrat and DM Sans (SIL OFL, licences in `assets/lumen/font/licenses`) are bundled as
subset TTFs and rendered by Minecraft's own TTF font provider with 6× oversampling. If you find text sits a pixel
too high or low on your setup, adjust `"shift"` in `assets/lumen/font/*.json`.

## Config files

`.minecraft/config/lumen/config.json` — modules, keybinds, theme, window state.
`.minecraft/config/lumen/layouts/*.json` — saved HUD layouts.

## Versions

| | |
|---|---|
| Minecraft | 1.21.4 |
| Yarn | 1.21.4+build.8 |
| Fabric Loader | 0.16.14 (requires ≥ 0.16.9 at runtime) |
| Fabric API | 0.119.4+1.21.4 |
| Fabric Loom | 1.10.5 |
| Gradle | 8.14.3 (wrapper included) |
| Java | 21 |
