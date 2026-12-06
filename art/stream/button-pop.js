// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
import { ramp, at, burst, fly, seg, ease, WHITE, TAU } from "../../core/index.js";

// A controller button press for a stream overlay: a white snap at the rim, a thin ring that eases out and
// cools from white to the accent blue, and a few short sparks flicked off past it. Snappy, gone in a quarter second.
export const meta = {
  name: "Button pop",
  desc: "A button press: a white snap at the rim, a thin ring easing out and cooling to blue, a few short sparks past it.",
  tags: ["ui", "press", "ring", "hud"],
  size: [40, 40],
  origin: [20, 20],
  duration: 0.22,
  loop: false,
  fps: 30,
  bg: "dark",
  options: { palette: ["#1b2a4a", "#2f4f8f", "#4f7fd6", "#8ab4f8", "#d8e6ff"], seed: 3, radius: 6 },
};

export function draw(p, t, o) {
  const C = ramp(o.palette), r0 = o.radius;
  if (t < 0.03) {
    // Hero frame: the rim of the button flashes white.
    p.ring(0, 0, r0 + 1, 1.6, WHITE);
    p.glow(0, 0, 14, C[4], 0.5);
    return;
  }
  const u = seg(t, 0.03, 0.2), r = r0 + 1 + ease.outCubic(u) * 6;
  if (u < 1) {
    p.ring(0, 0, r, u < 0.3 ? 1.5 : 1, at([WHITE, C[4], C[3], C[2]], u), 1 - ease.inQuad(u) * 0.9);
    p.glowRing(0, 0, r, C[3], 0.3 * (1 - u));
  }
  // Sparks: six short streaks thrown out past the ring, each its own angle, speed and life.
  burst(6, o.seed, (R, i) => {
    const a = (i / 6) * TAU + R.range(-0.4, 0.4), sp = R.range(150, 210), life = R.range(0.12, 0.18);
    const st = t - 0.02;
    if (st < 0 || st > life) return;
    const k = st / life, dx = Math.cos(a), dy = Math.sin(a);
    const [x, y] = fly(dx * (r0 + 2), dy * (r0 + 2), dx * sp, dy * sp, st, 0, 14);
    const [tx, ty] = fly(dx * (r0 + 2), dy * (r0 + 2), dx * sp, dy * sp, Math.max(0, st - 0.025), 0, 14);
    p.line(tx, ty, x, y, at([WHITE, C[4], C[3]], k), 1 - k * 0.7);
    p.light(x, y, C[3], 0.35 * (1 - k));
  });
}
