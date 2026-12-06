# Stream overlay art

The stream overlay's controllers and press effect are drawn in code with
[pixelfx](https://github.com/patch-gg/pixelfx) (MIT) and baked into the PNGs the mod loads, in
`core/src/main/resources/ai/resincore/resincontroller/core/stream/`.

- `controller-pad.js`: the pixelfx effect `ui/controller-pad`. It draws an Xbox-style or PlayStation-style pad (Nintendo
  labels on request), dark or white, one part at a time (`part`, `pressed`) or as a demo (`part: "all"`).
- `button-pop.js`: the pixelfx effect `ui/button-pop`, the burst round a pressed button.
- `bake-controller.mjs`: renders every part of every pad and colour and packs them into `stream-<colour>-<pad>.png` with
  a `.txt` saying where each part goes.

To bake them again, in a pixelfx checkout:

```
cp controller-pad.js button-pop.js <pixelfx>/src/fx/ui/
cp bake-controller.mjs <pixelfx>/
cd <pixelfx>
node bake-controller.mjs <this repo>/core/src/main/resources/ai/resincore/resincontroller/core/stream
node tools/render.mjs ui/button-pop --sheet
cp records/ui/button-pop/button-pop.png <this repo>/core/src/main/resources/ai/resincore/resincontroller/core/stream/stream-press.png
```

`node tools/render.mjs ui/controller-pad --opts '{"family":"playstation","colour":"white"}'` shows the demo.
