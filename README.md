# Resin Controller

Play Minecraft with a controller: ResinCraft's controller mod, the one ResinCraft Launcher's "Play with a controller"
switch installs.

| Minecraft | Loaders | Branch | Built on | Also needs |
|---|---|---|---|---|
| 26.1 – 26.3 (beta) | Fabric, NeoForge | [`26.x`](../../tree/26.x) | Controlify | YACL |
| 1.21 – 1.21.11 | Fabric, NeoForge | [`main`](../../tree/main) | Controlify | YACL |
| 1.20.5 – 1.20.6 (beta) | Fabric, NeoForge | [`1.20.6`](../../tree/1.20.6) | Controlify | YACL, Fabric API on Fabric |
| 1.20.4 | Forge, NeoForge, Fabric | [`1.20.4`](../../tree/1.20.4) | Controllable | Framework, Fabric API on Fabric |
| 1.20.3 | Fabric | [`1.20.3`](../../tree/1.20.3) | Controlify | YACL, Fabric API |
| 1.20.2 | Fabric | [`1.20.2`](../../tree/1.20.2) | Controlify | YACL, Fabric API |
| 1.20.1 | Forge, Fabric | [`1.20.1`](../../tree/1.20.1) | Controllable | Framework, Fabric API on Fabric |
| 1.19.4 | Fabric | [`1.19.4`](../../tree/1.19.4) | Controlify | YACL, Fabric API |
| 1.19.4 | Forge | [`1.19.4-forge`](../../tree/1.19.4-forge) | Controllable | Framework |
| 1.19.3 | Fabric | [`1.19.3`](../../tree/1.19.3) | MidnightControls | Fabric API |
| 1.19 – 1.19.2 | Fabric | [`1.19.2`](../../tree/1.19.2) | MidnightControls | Fabric API |
| 1.18.2 | Fabric | [`1.18.2`](../../tree/1.18.2) | MidnightControls | Fabric API |
| 1.17 – 1.17.1 | Fabric | [`1.17`](../../tree/1.17) | LambdaControls | Fabric API |
| 1.16.2 – 1.16.5 | Fabric | [`1.16.5`](../../tree/1.16.5) | LambdaControls | Fabric API |
| 1.15 – 1.15.2 | Fabric | [`1.15.2`](../../tree/1.15.2) | LambdaControls | Fabric API |
| 1.12.2 | Forge | [`1.12.2`](../../tree/1.12.2) | Controllable | nothing |

Fabric files also work on Quilt. Downloads are on the [Releases](../../releases) page; each file's name says its loader
and every Minecraft version it runs on. [YACL](https://modrinth.com/mod/yacl) and
[Fabric API](https://modrinth.com/mod/fabric-api) are on Modrinth;
[Framework](https://www.curseforge.com/minecraft/mc-mods/framework) is on CurseForge.

Resin Controller is a modified version of these mods, and all credit for how it works goes to their authors:
[Controlify](https://github.com/isXander/Controlify) by isXander (LGPL-3.0),
[Controllable](https://github.com/MrCrayfish/Controllable) by MrCrayfish (MIT; GPL-3.0 for 1.12.2 and 1.19.4),
[MidnightControls](https://github.com/TeamMidnightDust/MidnightControls) by TeamMidnightDust and
[LambdaControls](https://github.com/LambdAurora/LambdaControls) by LambdAurora (both MIT). Please don't report Resin
Controller's problems to them. Each branch's `NOTICE.md` says what changed there and its `LICENSE` gives its license.

NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.

---

*The original project's README follows.*

# LambdaControls

<!-- modrinth_exclude.start -->
![Java 16](https://img.shields.io/badge/language-Java%2016-9B599A.svg?style=flat-square) <!-- modrinth_exclude.end -->
[![GitHub license](https://img.shields.io/github/license/LambdAurora/LambdaControls?style=flat-square)](https://raw.githubusercontent.com/LambdAurora/LambdaControls/master/LICENSE)
![Environment: Client](https://img.shields.io/badge/environment-client-1976d2?style=flat-square)
[![Mod loader: Fabric]][fabric] <!-- modrinth_exclude.start -->
![Version](https://img.shields.io/github/v/tag/LambdAurora/LambdaControls?label=version&style=flat-square)
[![CurseForge](http://cf.way2muchnoise.eu/title/354231.svg)](https://www.curseforge.com/minecraft/mc-mods/lambdacontrols)
<!-- modrinth_exclude.end -->

A Fabric Minecraft mod which adds better controls, reach-around and controller support.

## What's this mod?

This mod adds better controls, reach-around features, etc.

Haven't you dreamed to travel in your modded Minecraft world with your controller? Yes? Then this mod is made for you!

This mod also adds controller support.

## ✅ Features:

- Controller support
- Touchscreen support (very experimental and buggy).
- Keyboard controls to look around.
- Toggleable on screen button indicator (like in Bedrock Edition).
- Vertical reach-around.
- Many Bedrock Edition features:
   - Toggleable fly drifting
   - Front block placing (be careful with this one)
- New controls settings!
- Many options in config to change to your liking.
- Many controllers supported and in a simply way your own controller mappings.
- An easy API for developers to add their own button bindings.

## 🎮 Supported Controllers:

- Dualshock controllers
- Xbox controllers
- Switch Pro controllers
- Joycons
- And many more!

## Screenshots

![controller_controls](images/controller_controls.png)
![controller_options](images/controller_options.png)

<!-- modrinth_exclude.start -->
## Build

Just do `./gradlew build` and everything should build just fine!
<!-- modrinth_exclude.end -->

[fabric]: https://fabricmc.net
[Mod loader: Fabric]: https://img.shields.io/badge/modloader-Fabric-1976d2?style=flat-square&logo=data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAACAAAAAgCAYAAABzenr0AAAACXBIWXMAAAsTAAALEwEAmpwYAAAFHGlUWHRYTUw6Y29tLmFkb2JlLnhtcAAAAAAAPD94cGFja2V0IGJlZ2luPSLvu78iIGlkPSJXNU0wTXBDZWhpSHpyZVN6TlRjemtjOWQiPz4gPHg6eG1wbWV0YSB4bWxuczp4PSJhZG9iZTpuczptZXRhLyIgeDp4bXB0az0iQWRvYmUgWE1QIENvcmUgNS42LWMxNDIgNzkuMTYwOTI0LCAyMDE3LzA3LzEzLTAxOjA2OjM5ICAgICAgICAiPiA8cmRmOlJERiB4bWxuczpyZGY9Imh0dHA6Ly93d3cudzMub3JnLzE5OTkvMDIvMjItcmRmLXN5bnRheC1ucyMiPiA8cmRmOkRlc2NyaXB0aW9uIHJkZjphYm91dD0iIiB4bWxuczp4bXA9Imh0dHA6Ly9ucy5hZG9iZS5jb20veGFwLzEuMC8iIHhtbG5zOmRjPSJodHRwOi8vcHVybC5vcmcvZGMvZWxlbWVudHMvMS4xLyIgeG1sbnM6cGhvdG9zaG9wPSJodHRwOi8vbnMuYWRvYmUuY29tL3Bob3Rvc2hvcC8xLjAvIiB4bWxuczp4bXBNTT0iaHR0cDovL25zLmFkb2JlLmNvbS94YXAvMS4wL21tLyIgeG1sbnM6c3RFdnQ9Imh0dHA6Ly9ucy5hZG9iZS5jb20veGFwLzEuMC9zVHlwZS9SZXNvdXJjZUV2ZW50IyIgeG1wOkNyZWF0b3JUb29sPSJBZG9iZSBQaG90b3Nob3AgQ0MgMjAxOCAoV2luZG93cykiIHhtcDpDcmVhdGVEYXRlPSIyMDE4LTEyLTE2VDE2OjU0OjE3LTA4OjAwIiB4bXA6TW9kaWZ5RGF0ZT0iMjAxOS0wNy0yOFQyMToxNzo0OC0wNzowMCIgeG1wOk1ldGFkYXRhRGF0ZT0iMjAxOS0wNy0yOFQyMToxNzo0OC0wNzowMCIgZGM6Zm9ybWF0PSJpbWFnZS9wbmciIHBob3Rvc2hvcDpDb2xvck1vZGU9IjMiIHBob3Rvc2hvcDpJQ0NQcm9maWxlPSJzUkdCIElFQzYxOTY2LTIuMSIgeG1wTU06SW5zdGFuY2VJRD0ieG1wLmlpZDowZWRiMWMyYy1mZjhjLWU0NDEtOTMxZi00OTVkNGYxNGM3NjAiIHhtcE1NOkRvY3VtZW50SUQ9InhtcC5kaWQ6MGVkYjFjMmMtZmY4Yy1lNDQxLTkzMWYtNDk1ZDRmMTRjNzYwIiB4bXBNTTpPcmlnaW5hbERvY3VtZW50SUQ9InhtcC5kaWQ6MGVkYjFjMmMtZmY4Yy1lNDQxLTkzMWYtNDk1ZDRmMTRjNzYwIj4gPHhtcE1NOkhpc3Rvcnk+IDxyZGY6U2VxPiA8cmRmOmxpIHN0RXZ0OmFjdGlvbj0iY3JlYXRlZCIgc3RFdnQ6aW5zdGFuY2VJRD0ieG1wLmlpZDowZWRiMWMyYy1mZjhjLWU0NDEtOTMxZi00OTVkNGYxNGM3NjAiIHN0RXZ0OndoZW49IjIwMTgtMTItMTZUMTY6NTQ6MTctMDg6MDAiIHN0RXZ0OnNvZnR3YXJlQWdlbnQ9IkFkb2JlIFBob3Rvc2hvcCBDQyAyMDE4IChXaW5kb3dzKSIvPiA8L3JkZjpTZXE+IDwveG1wTU06SGlzdG9yeT4gPC9yZGY6RGVzY3JpcHRpb24+IDwvcmRmOlJERj4gPC94OnhtcG1ldGE+IDw/eHBhY2tldCBlbmQ9InIiPz4/HiGMAAAAtUlEQVRYw+XXrQqAMBQF4D2P2eBL+QIG8RnEJFaNBjEum+0+zMQLtwwv+wV3ZzhhMDgfJ0wUSinxZUQWgKos1JP/AbD4OneIDyQPwCFniA+EJ4CaXm4TxAXCC0BNHgLhAdAnx9hC8PwGSRtAFVMQjF7cNTWED8B1cgwW20yfJgAvrssAsZ1cB3g/xckAxr6FmCDU5N6f488BrpCQ4rQBJkiMYh4ACmLzwOQF0CExinkCsvw7vgGikl+OotaKRwAAAABJRU5ErkJggg==
