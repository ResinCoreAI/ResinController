// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
// A sheet of every look, dark and white, mid-demo: node preview-looks.mjs out.png [t]
import { writeFileSync } from "node:fs";
import { createFrame, createFx, composite, hex } from "./src/core/index.js";
import { encodePNG } from "./tools/lib/png.mjs";
import * as pad from "./src/fx/ui/controller-pad.js";
const W = 360, H = 300, fams = pad.FAMILIES, cols = ["dark", "white"], t = +(process.argv[3] ?? 0.5);
const SW = W * cols.length, SH = H * fams.length, out = new Uint8ClampedArray(SW * SH * 4), bg = hex("#2a3a2a");
fams.forEach((family, r) => cols.forEach((colour, c) => {
  const f = createFrame(W, H), fx = createFx(pad, { family, colour });
  fx.update(t); fx.draw(f);
  const rgba = new Uint8ClampedArray(W * H * 4);
  composite(f, rgba, bg);
  for (let y = 0; y < H; y++) out.set(rgba.subarray(y * W * 4, (y + 1) * W * 4), ((r * H + y) * SW + c * W) * 4);
}));
writeFileSync(process.argv[2], encodePNG(SW, SH, out));
