// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
// Bakes ui/controller-pad, part by part, into the atlases the Resin Controller stream overlay loads:
// stream-<colour>-<family>.png and a .txt saying where each part is. Usage: node bake-controller.mjs <out dir>
import { writeFileSync } from "node:fs";
import { join } from "node:path";
import { createFrame, createFx, composite } from "./src/core/index.js";
import { encodePNG } from "./tools/lib/png.mjs";
import * as pad from "./src/fx/ui/controller-pad.js";

const OUT = process.argv[2], W = 360, H = 300, K = 3, AW = 512;
function render(o) {
  const f = createFrame(W, H), fx = createFx(pad, o);
  fx.draw(f);
  const rgba = new Uint8ClampedArray(W * H * 4);
  composite(f, rgba, null);
  let x0 = W, y0 = H, x1 = -1, y1 = -1;
  for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) if (rgba[(y * W + x) * 4 + 3]) {
    x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y);
  }
  return x1 < 0 ? null : { rgba, x: x0, y: y0, w: x1 - x0 + 1, h: y1 - y0 + 1 };
}
for (const family of pad.FAMILIES) for (const colour of ["dark", "white"]) {
  const list = [];
  for (const id of pad.ORDER) for (const pressed of id === "body" || id === "dpad" ? [false] : [false, true]) {
    const r = render({ family, colour, part: id, pressed });
    if (r) list.push({ id: id + (pressed ? "_p" : ""), ...r });
  }
  list.sort((a, b) => b.h - a.h);
  let x = 0, y = 0, row = 0;
  for (const e of list) {
    if (x + e.w > AW) { x = 0; y += row + 1; row = 0; }
    e.ax = x; e.ay = y; x += e.w + 1; row = Math.max(row, e.h);
  }
  const AH = y + row, img = new Uint8ClampedArray(AW * AH * 4);
  const lines = [`# Resin Controller stream overlay parts, drawn by pixelfx ui/controller-pad: id = atlas x, y, w, h, place x, y (pixels, ${K} to a grid unit)`, `k = ${K}`];
  for (const e of list) {
    for (let j = 0; j < e.h; j++) for (let i = 0; i < e.w; i++) for (let c = 0; c < 4; c++)
      img[((e.ay + j) * AW + e.ax + i) * 4 + c] = e.rgba[((e.y + j) * W + e.x + i) * 4 + c];
    lines.push(`${e.id} = ${e.ax}, ${e.ay}, ${e.w}, ${e.h}, ${e.x}, ${e.y}`);
  }
  // Where each button sits, for the host's layout: place.<id> = x, y, size (grid units).
  for (const [id, [px, py, size]] of Object.entries(pad.places(family))) lines.push(`place.${id} = ${px.toFixed(2)}, ${py.toFixed(2)}, ${size.toFixed(2)}`);
  lines.push(`stick.travel = ${pad.STICK_TRAVEL}`);
  const name = join(OUT, `stream-${colour}-${family}`);
  writeFileSync(name + ".png", encodePNG(AW, AH, img));
  writeFileSync(name + ".txt", lines.join("\n") + "\n");
  console.log(family, colour, list.length, "parts", AW + "x" + AH);
}
