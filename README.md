# Resin Controller

Play Minecraft Java Edition with a gamepad. Client side only; it needs no other mods.

- Move and look with the sticks, attack and use on the triggers, hotbar on the bumpers.
- Menus and inventories with a cursor, or jump between slots and buttons with the D-pad.
- On-screen keyboard for chat, signs, books and text fields.
- Rumble when you get hurt (Xbox-style pads on Windows for now).
- Every button can be rebound, in game, with the controller.
- Button icons match your pad: Xbox, PlayStation, Nintendo or generic.
- Stream overlay, off until you turn it on: a live picture of your controller in a corner of the screen for streams
  and videos. It is drawn like the pad you hold (Xbox, PlayStation or Nintendo style), or in any look you pick
  (those three, a retro pad or a cube pad), dark or white: held buttons light up and sink, sticks move, triggers slide in, a press effect can burst round each press, and a counter can
  show how many presses there have been.
  Controller and button skins are PNGs in `config/resincontroller-skins` (Controller settings > Stream > Skins
  folder makes examples to start from).

Settings: the **Controller** button in the pause menu, Mod Menu on Fabric, or the mods list on NeoForge.

## Default buttons

| Playing | | Menus | | Keyboard | |
|---|---|---|---|---|---|
| Left stick | Move | Left stick | Cursor | D-pad / left stick | Pick a key |
| Right stick | Look | Right stick | Scroll | A | Type |
| A | Jump | A | Click / take | X | Backspace |
| B | Sneak | X | Right click / split | Y | Space |
| RT / LT | Attack / use | Y | Quick move | Left stick click | Shift |
| LB / RB | Hotbar | B / Start | Back | Right stick click | Symbols |
| Y | Inventory | LB / RB | Tabs | LB / RB | Move the text cursor |
| X | Swap hands | D-pad | Jump to slot or button | Start | Enter |
| D-pad | Perspective, chat, drop, advancements | Back / View | Keyboard | B | Done |
| Left / right stick click | Sprint / pick block | | | | |
| Back / View (hold) | Player list | | | | |
| Start | Pause | | | | |

Pads GLFW doesn't know can be added with SDL_GameControllerDB mapping lines in
`config/resincontroller-mappings.txt`; the log names the GUID of any joystick without a mapping.

## Building

`./gradlew build` (JDK 25 to run Gradle; the mod itself targets Java 21 on 1.21.1). Jars land in
`mc/<version>/<loader>/build/libs/` named `ResinController-<version>-<loader>-<minecraft versions>.jar`.

See [PLAN.md](PLAN.md) for the design, the version plan and how to run the automated in-game test.

## License

Copyright (C) 2026 Puirkle. Licensed under the GNU Affero General Public License v3.0 only; see [LICENSE](LICENSE).
