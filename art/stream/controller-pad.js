// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
import { fit, mix, hex, WHITE, clamp, TAU } from "../../core/index.js";

// A game controller seen from above, for a stream overlay, in five looks: Xbox, PlayStation and Nintendo style, a
// retro dogbone pad with sticks and a cube-style pad; dark or white plastic. Every look has two moving sticks. Every moving part is drawn on its own (option `part`) so a host can
// light, sink and move them one by one; `part: "all"` plays a demo of presses, pulls and stick turns.
// Plastic is shaded from a height field in hard ramp steps, lit from the top left. Held parts turn the accent blue
// and glow; the guide ring and the touchpad's light bars glow too.
export const meta = {
  name: "Controller pad",
  desc: "A top-down game controller for a stream overlay, part by part: held buttons light up blue, sink and glow; triggers slide, sticks move.",
  tags: ["ui", "hud", "controller", "stream", "gamepad"],
  size: [360, 300],
  origin: [0, 0],
  duration: 2.4,
  loop: true,
  fps: 10,
  bg: "dark",
  options: {
    family: "xbox", // xbox | playstation | nintendo | retro | cube
    colour: "dark", // dark | white
    part: "all",
    pressed: false,
    palette: ["#0d1a3a", "#15306a", "#1f4c9e", "#2f6ccf", "#4f8fe8", "#7fb2f6", "#b5d4ff", "#e8f2ff"],
    seed: 1,
  },
};

// ---- plastic ---------------------------------------------------------------------------------------------------
const PLASTIC = {
  dark: ["#07080c", "#0e1117", "#161a22", "#1f242e", "#29303b", "#353d4a", "#46505f", "#5d6879"],
  white: ["#5b6374", "#78819a", "#97a0b2", "#b4bbc9", "#cad0db", "#dce1e9", "#ebeef3", "#f9fafc"],
  black: ["#06070a", "#0c0e13", "#13161c", "#1b1f27", "#242a33", "#2f3641", "#3e4653", "#525c6b"],
};
const EDGE = { dark: ["#040508", "#2a303b"], white: ["#3d4555", "#b4bbc9"], black: ["#040508", "#242a33"] };
const LETTER = { A: "#62c45a", B: "#e4524e", X: "#508cec", Y: "#f0c440", crs: "#7c9cec", cir: "#e86064", sqr: "#de88c8", tri: "#56c8aa" };
const K = 3; // pixels per grid unit: the overlay's grid is 120 x 100

// ---- signed distances, grid units, positive inside ---------------------------------------------------------------
function spline(pts) {
  const out = [], n = pts.length;
  for (let i = 0; i < n; i++) {
    const p0 = pts[(i - 1 + n) % n], p1 = pts[i], p2 = pts[(i + 1) % n], p3 = pts[(i + 2) % n];
    for (let k = 0; k < 8; k++) {
      const t = k / 8, t2 = t * t, t3 = t2 * t;
      const f = (a, b, c, d) => 0.5 * (2 * b + (-a + c) * t + (2 * a - 5 * b + 4 * c - d) * t2 + (-a + 3 * b - 3 * c + d) * t3);
      out.push([f(p0[0], p1[0], p2[0], p3[0]), f(p0[1], p1[1], p2[1], p3[1])]);
    }
  }
  return out;
}
const sdPoly = (poly) => (x, y) => {
  let inside = false, best = Infinity;
  for (let i = 0, j = poly.length - 1; i < poly.length; j = i++) {
    const [xi, yi] = poly[i], [xj, yj] = poly[j];
    if (yi > y !== yj > y && x < ((xj - xi) * (y - yi)) / (yj - yi) + xi) inside = !inside;
    const ex = xi - xj, ey = yi - yj, u = clamp(((x - xj) * ex + (y - yj) * ey) / (ex * ex + ey * ey || 1));
    const dx = x - xj - ex * u, dy = y - yj - ey * u, d = dx * dx + dy * dy;
    if (d < best) best = d;
  }
  return (inside ? 1 : -1) * Math.sqrt(best);
};
const sdCurve = (pts) => sdPoly(spline(pts));
const sdCircle = (cx, cy, r) => (x, y) => r - Math.hypot(x - cx, y - cy);
const sdBox = (x0, y0, x1, y1, r) => (x, y) => {
  const hx = (x1 - x0) / 2 - r, hy = (y1 - y0) / 2 - r, qx = Math.abs(x - (x0 + x1) / 2) - hx, qy = Math.abs(y - (y0 + y1) / 2) - hy;
  return r - (Math.hypot(Math.max(qx, 0), Math.max(qy, 0)) + Math.min(Math.max(qx, qy), 0));
};
const sdUnion = (...s) => (x, y) => Math.max(...s.map((f) => f(x, y)));
const sdInter = (a, b) => (x, y) => Math.min(a(x, y), b(x, y));
const sdMinus = (a, b) => (x, y) => Math.min(a(x, y), -b(x, y));
const ease = (v) => 1 - (1 - v) * (1 - v);
const bevel = (d, r) => ease(clamp(d / r));

// ---- shading ----------------------------------------------------------------------------------------------------
const BAYER = [0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5].map((v) => (v + 0.5) / 16);
const LD = (() => { const v = [-1, -1.15, 1.25], l = Math.hypot(...v); return v.map((c) => c / l); })();
const HALF = (() => { const v = [LD[0], LD[1], LD[2] + 1], l = Math.hypot(...v); return v.map((c) => c / l); })();
const cache = new Map();

/**
 * One piece of lit plastic. sd: its shape; height(x, y, d): its surface (d = distance in from the edge);
 * ramp(x, y): its ramp (two-tone plastic); box: [x0, y0, x1, y1] in grid units to scan.
 * o: { shadow (px), glow (color), spec, base, rim, edge: [dark, lit] }.
 */
function piece(p, key, sd, height, ramp, box, o = {}) {
  let L = cache.get(key);
  if (!L) {
    const x0 = Math.max(0, Math.floor(box[0] * K) - 2), y0 = Math.max(0, Math.floor(box[1] * K) - 2);
    const x1 = Math.min(360, Math.ceil(box[2] * K) + 2), y1 = Math.min(300, Math.ceil(box[3] * K) + 2);
    const w = x1 - x0, h = y1 - y0, inside = new Uint8Array(w * h), H = new Float32Array(w * h), R = new Array(w * h);
    for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
      const gx = (x0 + x + 0.5) / K, gy = (y0 + y + 0.5) / K, d = sd(gx, gy), i = y * w + x;
      if (d <= 0) continue;
      inside[i] = 1; H[i] = height(gx, gy, d); R[i] = ramp(gx, gy);
    }
    L = { x0, y0, w, h, inside, H, R };
    cache.set(key, L);
  }
  const { x0, y0, w, h, inside, H, R } = L;
  const at = (x, y) => x >= 0 && y >= 0 && x < w && y < h && inside[y * w + x];
  const hv = (x, y, i0) => (at(x, y) ? H[y * w + x] : H[i0] - 0.4);
  // Drop shadow: see-through black, down and right, under the piece.
  if (o.shadow) for (let y = 0; y < h; y++) for (let x = 0; x < w; x++)
    if (inside[y * w + x] && !at(x + o.shadow, y + o.shadow)) p.blend(x0 + x + o.shadow, y0 + y + o.shadow, hex("#000000"), 0.38);
  const spec = o.spec ?? 0.3, base = o.base ?? 0.56;
  for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) {
    const i = y * w + x;
    if (!inside[i]) continue;
    const sx = ((hv(x + 1, y, i) - hv(x - 1, y, i)) * K) / 2, sy = ((hv(x, y + 1, i) - hv(x, y - 1, i)) * K) / 2;
    const nl = Math.hypot(sx, sy, 1), n0 = -sx / nl, n1 = -sy / nl, n2 = 1 / nl;
    const diff = n0 * LD[0] + n1 * LD[1] + n2 * LD[2];
    const sp = Math.pow(Math.max(0, n0 * HALF[0] + n1 * HALF[1] + n2 * HALF[2]), 28);
    const X = x0 + x, Y = y0 + y, r = R[i], n = r.length;
    let v = base + (diff - LD[2]) * 1.25 + sp * spec - (Y / 300 - 0.5) * 0.35 - (X / 360 - 0.5) * 0.08;
    // Hard steps, with a thin ordered-dither seam where two steps meet.
    const f = clamp(v) * (n - 1), k = Math.floor(f), fr = f - k;
    let step = Math.min(n - 1, k + (BAYER[((Y & 3) << 2) | (X & 3)] < clamp((fr - 0.5) / 0.2 + 0.5) ? 1 : 0));
    // The rim that faces the light is a step brighter.
    if (!at(x - 1, y) || !at(x, y - 1)) step = Math.min(n - 1, step + 1);
    p.px(X, Y, r[step]);
    if (o.glow) p.light(X, Y, o.glow, 0.1);
  }
  // Outline: lit on the side the light comes from, dark elsewhere.
  const [dark, lit] = o.edge;
  for (let y = -1; y <= h; y++) for (let x = -1; x <= w; x++) {
    if (at(x, y)) continue;
    const away = at(x + 1, y) || at(x, y + 1), toward = at(x - 1, y) || at(x, y - 1);
    if (away || toward) p.px(x0 + x, y0 + y, away && !toward ? lit : dark);
  }
}

// ---- the pads (grid units) ---------------------------------------------------------------------------------------
const mirrored = (half) => [...half, ...half.slice(1, -1).reverse().map(([x, y]) => [120 - x, y])];
const flipX = (pts) => pts.map(([x, y]) => [120 - x, y]);
const bounds = (pts) => [Math.min(...pts.map((q) => q[0])), Math.min(...pts.map((q) => q[1])), Math.max(...pts.map((q) => q[0])), Math.max(...pts.map((q) => q[1]))];
/** An 8-step plastic ramp around one colour, for coloured buttons and sticks. */
const tint = (base) => {
  const c = hex(base), k = hex("#000000");
  return [mix(c, k, 0.82), mix(c, k, 0.66), mix(c, k, 0.5), mix(c, k, 0.34), mix(c, k, 0.17), c, mix(c, WHITE, 0.3), mix(c, WHITE, 0.6)];
};
const sdOct = (cx, cy, r) => (x, y) => {
  let m = -Infinity;
  for (let i = 0; i < 8; i++) { const a = (i * TAU) / 8 + TAU / 16; m = Math.max(m, (x - cx) * Math.cos(a) + (y - cy) * Math.sin(a)); }
  return r - m;
};
const sdKidney = (cx, cy, R, a0, a1, w) => (x, y) => {
  const a = clamp(Math.atan2(y - cy, x - cx), a0, a1);
  return w - Math.hypot(x - cx - R * Math.cos(a), y - cy - R * Math.sin(a));
};
const sdRot = (sd, cx, cy, ang) => (x, y) => {
  const c = Math.cos(-ang), s = Math.sin(-ang), dx = x - cx, dy = y - cy;
  return sd(cx + dx * c - dy * s, cy + dx * s + dy * c);
};
const sdSmooth = (k, ...s) => (x, y) => s.map((f) => f(x, y)).reduce((a, b) => {
  const h = clamp(0.5 + (0.5 * (a - b)) / k);
  return b + (a - b) * h + k * h * (1 - h);
});
/** Four face buttons in a diamond: south (a), east (b), west (x), north (y). */
const diamond = (cx, cy, gap, r, labels, inks, fills = []) => {
  const out = {};
  [["a", 0, 1], ["b", 1, 0], ["x", -1, 0], ["y", 0, -1]].forEach(([id, dx, dy], i) =>
    (out[id] = { x: cx + dx * gap, y: cy + dy * gap, r, label: labels[i], ink: inks[i], fill: fills[i] }));
  return out;
};

const XB_OUT = mirrored([[60, 21.5], [52, 21], [44, 19.6], [36, 18.2], [27, 17.6], [19, 18.6], [12.5, 21.6], [7.5, 26], [4.2, 32],
  [2.4, 40], [2, 48], [2.8, 57], [4.6, 66], [7, 75], [9.6, 84], [12.6, 91], [16.6, 95.6], [21.6, 97.2], [26.6, 96.4],
  [31.4, 93.6], [35.6, 89.4], [39.6, 84.4], [44.6, 80.4], [51.6, 78.2], [60, 77.6]]);
const PS_OUT = mirrored([[60, 19.6], [50, 19.6], [40, 19.6], [32, 19.2], [24, 18.2], [16, 18.6], [10, 21], [6, 25.6], [3.6, 32],
  [2.2, 40], [2, 48], [2.8, 56], [4.2, 64], [5.8, 72], [7.4, 80], [9.4, 88], [12.4, 94], [16.8, 97.2], [21.8, 97.2],
  [25.8, 94.6], [28.4, 90], [30.6, 84.6], [33.8, 81.2], [40, 79.6], [50, 79], [60, 79]]);
const NS_OUT = mirrored([[60, 20.6], [50, 20.2], [40, 19], [30, 17.8], [21, 18], [14, 20.5], [9, 25], [5.6, 31], [3.4, 39],
  [2.6, 48], [3, 57], [4.4, 66], [6.4, 75], [8.8, 84], [12, 91], [16.6, 95.8], [22, 97], [27.4, 95.6], [31.4, 92],
  [34.6, 87], [38.6, 82], [44.6, 79], [52, 77.6], [60, 77.2]]);
const GC_OUT = mirrored([[60, 26], [50, 25], [40, 23], [30, 21], [21, 21], [13, 24], [7.5, 30], [4, 38], [2.6, 47], [3, 56],
  [5, 65], [8, 74], [11.6, 83], [16, 90], [21.6, 94], [27, 94], [31, 90.6], [33.4, 85], [35, 78], [38, 72.4], [44, 68.6],
  [52, 66.8], [60, 66.4]]);
const SFC = { red: "#d8443e", yellow: "#e8b830", blue: "#3f6fd8", green: "#3fa65a" };
const GREY_INK = ["#d6dae4", "#d6dae4", "#d6dae4", "#d6dae4"];

export const PADS = {
  xbox: {
    sd: sdCurve(XB_OUT), box: bounds(XB_OUT),
    trigger: [[13, 18], [15.6, 10.6], [22.4, 6.4], [32, 6], [39.6, 8.6], [43.4, 14], [41, 19.6], [17, 21.4]],
    bumper: [[7.5, 27], [10.5, 21], [17.5, 16.2], [27, 14], [37, 14.2], [45, 16.6], [48.4, 19.8], [44, 22.4], [30, 21.4], [16, 24.4], [10.5, 30]],
    ls: { x: 31, y: 42, r: 7, well: 9.6, style: "ticks" }, rs: { x: 75, y: 62, r: 7, well: 9.6, style: "ticks" },
    dpad: { x: 45, y: 62, style: "plus", arm: 8.4, w: 2.8, dish: 10.4 },
    face: diamond(89, 42, 8.2, 3.9, ["A", "B", "X", "Y"], [LETTER.A, LETTER.B, LETTER.X, LETTER.Y]),
    small: { back: { x: 51, y: 42, r: 2.4, kind: "view" }, start: { x: 69, y: 42, r: 2.4, kind: "menu" }, guide: { x: 60, y: 28.5, r: 4.4, kind: "guide" } },
  },
  playstation: {
    sd: sdCurve(PS_OUT), box: bounds(PS_OUT),
    trigger: [[11.6, 18.4], [14, 11], [20.4, 7], [30, 6.4], [37.4, 8.4], [40.6, 13.6], [38, 19.6], [16, 21.6]],
    bumper: [[7.5, 26], [10.5, 20.6], [17, 16.6], [27, 15.2], [37, 15.6], [40.6, 18.4], [37, 21], [20, 21.2], [12, 25], [10, 29]],
    ls: { x: 42, y: 62, r: 7, well: 9.6, style: "plain", plastic: "black" }, rs: { x: 78, y: 62, r: 7, well: 9.6, style: "plain", plastic: "black" },
    dpad: { x: 22.6, y: 43, style: "arrows" },
    face: diamond(97.4, 43, 8.2, 3.9, ["crs", "cir", "sqr", "tri"], [LETTER.crs, LETTER.cir, LETTER.sqr, LETTER.tri]),
    small: { back: { x: 32.4, y: 27, kind: "pill" }, start: { x: 87.6, y: 27, kind: "pill" }, guide: { x: 60, y: 66.5, r: 3, kind: "dot", plastic: "black" } },
    decor: [{ x: 60, y: 72.8, kind: "mute", plastic: "black" }],
    touchpad: [38, 20.4, 82, 44.5],
    middle: sdCurve(mirrored([[60, 44], [37, 44], [33, 46.6], [30.6, 52], [29.6, 60], [29.8, 70], [30.8, 78], [32, 86], [60, 86]])),
  },
  nintendo: {
    sd: sdCurve(NS_OUT), box: bounds(NS_OUT),
    trigger: [[12.6, 18.6], [15.4, 11], [22, 6.8], [31.6, 6.4], [39.4, 9], [43, 14.4], [40.6, 20], [16.6, 22]],
    bumper: [[8, 27.4], [11, 21.6], [18, 16.8], [27.4, 14.6], [37.4, 14.8], [45, 17.2], [48, 20.4], [43.6, 23], [30, 22], [16.4, 25], [11, 30.4]],
    ls: { x: 31, y: 43, r: 6.8, well: 9.2, style: "ring", plastic: "black" }, rs: { x: 76, y: 63, r: 6.8, well: 9.2, style: "ring", plastic: "black" },
    dpad: { x: 44, y: 63, style: "plus", arm: 8, w: 2.7, dish: 10 },
    face: diamond(89, 43, 7.8, 3.7, ["B", "A", "Y", "X"], GREY_INK),
    small: { back: { x: 46, y: 32, r: 1.9, kind: "minus" }, start: { x: 74, y: 32, r: 1.9, kind: "plus" }, guide: { x: 68, y: 41, r: 2.5, kind: "home" } },
    decor: [{ x: 52, y: 41, kind: "capture" }],
  },
  retro: {
    sd: sdSmooth(4, sdCircle(30, 50, 24), sdCircle(90, 50, 24), sdBox(30, 29, 90, 73, 4)), box: [6, 26, 114, 74],
    trigger: [[13, 27], [16, 20], [23, 16.6], [32, 16.4], [40, 18.6], [43, 24], [40, 28], [16, 30]],
    bumper: [[9, 35], [12, 28.6], [18, 24.4], [27, 22.2], [36, 22.6], [44, 25.4], [46.4, 28.6], [40, 29.6], [28, 28.2], [18, 30], [12, 35]],
    ls: { x: 47, y: 63, r: 5.8, well: 7.8, style: "plain", plastic: "black" }, rs: { x: 73, y: 63, r: 5.8, well: 7.8, style: "plain", plastic: "black" },
    dpad: { x: 28, y: 47, style: "plus", arm: 7.6, w: 2.6, dish: 9.6 },
    face: diamond(92, 47, 7.6, 3.7, ["B", "A", "Y", "X"], ["#2a2008", "#2a0c0a", "#0c2412", "#0a1630"], [SFC.yellow, SFC.red, SFC.green, SFC.blue]),
    small: { back: { x: 53.5, y: 46, kind: "slant" }, start: { x: 66.5, y: 46, kind: "slant" }, guide: { x: 60, y: 36, r: 2, kind: "home" } },
  },
  cube: {
    sd: sdCurve(GC_OUT), box: bounds(GC_OUT),
    trigger: [[10, 26], [13, 17], [21, 12.4], [31, 12], [39, 14.6], [42, 20], [38, 25], [14, 28]],
    bumper: [[9, 30.5], [12, 25], [20, 21.2], [30, 20], [40, 21], [44, 24], [38, 25.8], [22, 25.6], [14, 28.6], [11, 33]], bumperFill: "#6a4fc4",
    ls: { x: 27, y: 44, r: 6.2, well: 9.4, style: "ticks", gate: "oct", fill: "#9aa0ad" },
    rs: { x: 80, y: 64, r: 4.4, well: 6.8, style: "dome", gate: "oct", fill: "#e8c23a" },
    dpad: { x: 39, y: 62, style: "plus", arm: 5.4, w: 2, dish: 6.8 },
    face: {
      a: { x: 91, y: 45, r: 5.6, label: "A", ink: "#f4fff4", fill: "#3fa64a" },
      b: { x: 80.6, y: 52.4, r: 3.2, label: "B", ink: "#fff2f2", fill: "#d23a3a" },
      x: { x: 91, y: 45, kind: "kidney", R: 9.4, a0: -0.9, a1: 0.55, w: 2.3, label: "X", ink: "#3a3f4a", fill: "#c9ced8" },
      y: { x: 91, y: 45, kind: "kidney", R: 9.4, a0: -2.55, a1: -1.45, w: 2.3, label: "Y", ink: "#3a3f4a", fill: "#c9ced8" },
    },
    small: { back: { x: 60, y: 36, r: 1.6, kind: "dot" }, start: { x: 60, y: 45, r: 2.4, kind: "dot" }, guide: { x: 60, y: 54, r: 1.6, kind: "dot" } },
  },
};
/** Moves a whole pad down the grid (the retro pad has no grips, so it sits lower to stay in the middle). */
function lower(P, dy) {
  const sd = P.sd, m = (pts) => pts.map(([x, y]) => [x, y + dy]), at = (o) => ({ ...o, y: o.y + dy });
  P.sd = (x, y) => sd(x, y - dy);
  P.box = [P.box[0], P.box[1] + dy, P.box[2], P.box[3] + dy];
  P.trigger = m(P.trigger); P.bumper = m(P.bumper);
  P.ls = at(P.ls); P.rs = at(P.rs); P.dpad = at(P.dpad);
  for (const k of Object.keys(P.face)) P.face[k] = at(P.face[k]);
  for (const k of Object.keys(P.small)) P.small[k] = at(P.small[k]);
}
lower(PADS.retro, 10);
export const FAMILIES = Object.keys(PADS);
const padOf = (family) => PADS[family] || PADS.xbox;
/** Where a face button's middle is: a kidney's is halfway round its arc. */
const faceMid = (f) => (f.kind === "kidney" ? [f.x + f.R * Math.cos((f.a0 + f.a1) / 2), f.y + f.R * Math.sin((f.a0 + f.a1) / 2)] : [f.x, f.y]);
const faceSd = (f) => (f.kind === "kidney" ? sdKidney(f.x, f.y, f.R, f.a0, f.a1, f.w) : sdCircle(f.x, f.y, f.r));
const ARMS = { up: [0, -1], down: [0, 1], left: [-1, 0], right: [1, 0] };

/** Where each button sits for a host's layout, in grid units: { id: [x, y, size] }. */
export function places(family) {
  const P = padOf(family), out = {};
  for (const [id, f] of Object.entries(P.face)) { const [x, y] = faceMid(f); out[id] = [x, y, f.kind === "kidney" ? f.w * 2 + 2 : f.r * 2]; }
  for (const id of ["ls", "rs"]) out[id] = [P[id].x, P[id].y, P[id].r * 2];
  const d = P.dpad, c = d.style === "arrows" ? 6.4 : (2.6 + d.arm) / 2, s = d.style === "arrows" ? 6.8 : d.w * 2;
  for (const [id, [dx, dy]] of Object.entries(ARMS)) out[id] = [d.x + dx * c, d.y + dy * c, s];
  for (const [id, f] of Object.entries(P.small)) out[id] = [f.x, f.y, f.r ? f.r * 2 : 4.4];
  const t = bounds(P.trigger), b = bounds(P.bumper);
  out.lt = [(t[0] + t[2]) / 2, t[1] + 4.5, 9]; out.rt = [120 - out.lt[0], out.lt[1], 9];
  out.lb = [(b[0] + b[2]) / 2, b[1] + 4, 8]; out.rb = [120 - out.lb[0], out.lb[1], 8];
  return out;
}

// ---- parts ------------------------------------------------------------------------------------------------------
const plastic = (name, on, C) => (on ? C : PLASTIC[name].map(hex));
const edges = (name, on) => (on ? [hex("#0a1430"), hex("#4f8fe8")] : EDGE[name].map(hex));
const fillRamp = (fill, name, on, C) => (on ? C : fill ? tint(fill) : PLASTIC[name].map(hex));
const fillEdge = (fill, name, on) => (on ? edges(name, true) : fill ? [mix(hex(fill), hex("#000000"), 0.88), mix(hex(fill), hex("#000000"), 0.4)] : EDGE[name].map(hex));
const btnPlastic = (o) => (o.colour === "white" ? "black" : "dark");

function body(p, o) {
  const P = padOf(o.family), outline = P.sd, wells = [];
  for (const id of ["ls", "rs"]) {
    const s = P[id];
    wells.push([s.gate === "oct" ? sdOct(s.x, s.y, s.well) : sdCircle(s.x, s.y, s.well), -1.1, 2.4]);
  }
  const d = P.dpad;
  if (d.style === "arrows") wells.push([sdUnion(sdBox(d.x - 3.9, d.y - 10.6, d.x + 3.9, d.y + 10.6, 3), sdBox(d.x - 10.6, d.y - 3.9, d.x + 10.6, d.y + 3.9, 3)), -0.45, 1.4]);
  else wells.push([sdCircle(d.x, d.y, d.dish), -0.7, 2]);
  if (P.touchpad) {
    const [x0, y0, x1, y1] = P.touchpad;
    wells.push([sdInter(outline, sdBox(x0, y0 - 3, x1, y1, 3.2)), 0.25, 0.9]);
    wells.push([sdInter(outline, sdBox(x0 + 0.8, y0 - 3, x1 - 0.8, y1 - 0.8, 2.6)), -0.08, 1.5]);
  }
  for (const f of Object.values(P.face)) {
    const sd = faceSd(f);
    wells.push([(x, y) => sd(x, y) + 0.9, -0.35, 1.2]);
  }
  for (const s of Object.values(P.small)) if (s.r) wells.push([sdCircle(s.x, s.y, s.r + 1), -0.3, 0.9]);
  const main = PLASTIC[o.colour].map(hex);
  const mid = (o.colour === "white" ? PLASTIC.black : PLASTIC.dark).map(hex), inMid = P.middle || (() => -1);
  piece(p, `body|${o.family}|${o.colour}`, outline,
    (x, y, dd) => wells.reduce((h, [s, amt, r]) => { const e = s(x, y); return e > 0 ? h + amt * bevel(e, r) : h; }, 1.6 * bevel(dd, 7)),
    (x, y) => (inMid(x, y) > 0 ? mid : main), P.box, { edge: EDGE[o.colour].map(hex) });
  if (P.touchpad) {
    // Light bars down both sides of the touchpad, and the speaker holes below it.
    const [x0, y0, x1, y1] = P.touchpad, C = fit(o.palette, 8);
    for (const gx of [x0 - 0.6, x1 + 0.6]) {
      const X = Math.round(gx * K) - (gx > 60 ? 1 : 0);
      for (let Y = Math.round((y0 + 2) * K); Y < Math.round((y1 - 3) * K); Y++) { p.px(X, Y, C[Y < (y0 + 8) * K ? 7 : 6]); p.light(X, Y, C[5], 0.25); }
      p.glowLine(X, (y0 + 2) * K, X, (y1 - 3) * K, 5, C[4], 0.18);
    }
    for (let r = 0; r < 2; r++) for (let c = 0; c < 6; c++) p.px(Math.round((56.2 + c * 1.5 + (r ? 0.75 : 0)) * K), Math.round((50.5 + r * 1.6) * K), hex(PLASTIC.black[0]));
  }
  for (const s of P.decor || []) small(p, { ...o, pressed: false }, "decor" + s.kind, s);
}

function shoulder(p, o, kind, side) {
  const P = padOf(o.family), pts = side === "l" ? P[kind] : flipX(P[kind]), on = o.pressed, C = fit(o.palette, 8);
  const sd = sdCurve(pts), b = bounds(pts), fill = kind === "bumper" ? P.bumperFill : null;
  if (kind === "bumper" && on) p.place(p.tx, p.ty + K);
  piece(p, `${kind}|${side}|${o.family}|${o.colour}|${on}`, sd, (x, y, d) => bevel(d, kind === "bumper" ? 1.2 : 1.6),
    () => fillRamp(fill, o.colour, on, C), b, { edge: fillEdge(fill, o.colour, on), glow: on ? C[5] : 0 });
  if (on) p.glow(((b[0] + b[2]) / 2) * K, ((b[1] + b[3]) / 2) * K, 16 * K, C[4], 0.28);
}

function stick(p, o, id) {
  const P = padOf(o.family), s = P[id], on = o.pressed, C = fit(o.palette, 8), { x: cx, y: cy, r: R } = s;
  const name = s.plastic || (o.colour === "white" ? "white" : "dark"), inner = R * 0.74;
  piece(p, `stick|${id}|${o.family}|${o.colour}|${on}`, sdCircle(cx, cy, R), (x, y, d) => {
    const r = Math.hypot(x - cx, y - cy), a = Math.atan2(y - cy, x - cx);
    if (s.style === "dome") return bevel(d, 1) + 0.9 * (1 - (r / R) ** 2);
    let top = 0.35 - 0.9 * (1 - (r / inner) ** 2);
    if (r > inner) top = 0.35 + (s.style === "ticks" ? 0.14 * Math.max(0, Math.cos(a * 22)) : s.style === "ring" ? 0.12 : 0);
    return bevel(d, 1.2) + top;
  }, () => fillRamp(s.fill, name, on, C), [cx - R, cy - R, cx + R, cy + R],
  { edge: fillEdge(s.fill, name, on), shadow: 3, spec: 0.45, glow: on ? C[5] : 0 });
  if (on) p.glow(cx * K, cy * K, (R + 4) * K, C[4], 0.32);
}

function dpad(p, o, dir) {
  const P = padOf(o.family), d = P.dpad, on = o.pressed, C = fit(o.palette, 8), { x: cx, y: cy } = d;
  const name = o.family === "playstation" ? (o.colour === "white" ? "white" : "dark") : o.family === "xbox" ? o.colour : btnPlastic(o);
  if (dir === "dpad") {
    const plus = sdUnion(sdBox(cx - d.w, cy - d.arm, cx + d.w, cy + d.arm, d.w / 2), sdBox(cx - d.arm, cy - d.w, cx + d.arm, cy + d.w, d.w / 2));
    piece(p, `dpad|${o.family}|${o.colour}`, plus, (x, y, dd) => bevel(dd, 1) - 0.25 * (1 - Math.min(1, Math.hypot(x - cx, y - cy) / d.arm)),
      () => PLASTIC[name].map(hex), [cx - d.arm, cy - d.arm, cx + d.arm, cy + d.arm], { edge: EDGE[name].map(hex), shadow: 2, spec: 0.5 });
    return;
  }
  const [dx, dy] = ARMS[dir];
  let sd, box;
  if (d.style === "arrows") {
    // Arrow keys: a block with its inner end pointed at the middle.
    const pts = [[-2.6, 3], [-2.6, 9.8], [2.6, 9.8], [2.6, 3], [0, 2.2]].map(([u, v]) => [cx + (dx ? v * dx : u), cy + (dy ? v * dy : u)]);
    sd = sdPoly(pts); box = bounds(pts);
  } else {
    const hub = Math.min(2.6, d.w);
    sd = sdMinus(dx ? sdBox(Math.min(cx, cx + dx * d.arm), cy - d.w, Math.max(cx, cx + dx * d.arm), cy + d.w, d.w / 2)
      : sdBox(cx - d.w, Math.min(cy, cy + dy * d.arm), cx + d.w, Math.max(cy, cy + dy * d.arm), d.w / 2), sdCircle(cx, cy, hub));
    box = [cx - d.arm, cy - d.arm, cx + d.arm, cy + d.arm];
  }
  if (on) p.place(p.tx, p.ty + 1);
  piece(p, `arm|${dir}|${o.family}|${o.colour}|${on}`, sd, (x, y, dd) => bevel(dd, d.style === "arrows" ? 0.9 : 1), () => plastic(name, on, C), box,
    { edge: edges(name, on), shadow: on ? 0 : 2, spec: 0.5, glow: on ? C[5] : 0 });
  if (on) p.glow((cx + dx * d.arm * 0.7) * K, (cy + dy * d.arm * 0.7) * K, 8 * K, C[4], 0.3);
}

function face(p, o, id) {
  const P = padOf(o.family), f = P.face[id], on = o.pressed, C = fit(o.palette, 8), name = btnPlastic(o);
  const sd = faceSd(f), [mx, my] = faceMid(f), ink = on ? WHITE : hex(f.ink);
  const ext = f.kind === "kidney" ? f.R + f.w : f.r;
  const height = f.kind === "kidney" ? (x, y, d) => bevel(d, 0.9) + 0.5 * clamp(d / f.w)
    : (x, y, d) => bevel(d, 0.9) + 0.8 * (1 - Math.min(1, Math.hypot(x - f.x, y - f.y) / f.r) ** 2);
  if (on) p.place(p.tx, p.ty + 1);
  piece(p, `face|${id}|${o.family}|${o.colour}|${on}`, sd, height, () => fillRamp(f.fill, name, on, C), [f.x - ext, f.y - ext, f.x + ext, f.y + ext],
    { edge: fillEdge(f.fill, name, on), shadow: on ? 0 : 2, spec: 0.8, base: 0.5, glow: on ? C[5] : 0 });
  const X = Math.round(mx * K), Y = Math.round(my * K), dim = mix(ink, hex("#000000"), 0.45), s = 4, label = f.label;
  if (label.length === 1) {
    if (!f.fill) p.text(label, X + 1, Y - 4, dim, { scale: 2, align: "center" });
    p.text(label, X, Y - 5, ink, { scale: 2, align: "center" });
  } else {
    const shape = (c, o2) => {
      const L = (a, b, e, g) => p.line(a + o2, b + o2, e + o2, g + o2, c);
      if (label === "tri") { L(X, Y - s, X - s, Y + s - 1); L(X - s, Y + s - 1, X + s, Y + s - 1); L(X + s, Y + s - 1, X, Y - s); }
      if (label === "sqr") { L(X - s + 1, Y - s + 1, X + s - 1, Y - s + 1); L(X + s - 1, Y - s + 1, X + s - 1, Y + s - 1); L(X + s - 1, Y + s - 1, X - s + 1, Y + s - 1); L(X - s + 1, Y + s - 1, X - s + 1, Y - s + 1); }
      if (label === "crs") { L(X - s + 1, Y - s + 1, X + s - 1, Y + s - 1); L(X - s + 1, Y + s - 1, X + s - 1, Y - s + 1); }
      if (label === "cir") for (let a = 0; a < 40; a++) p.px(Math.round(X + Math.cos((a / 40) * TAU) * s) + o2, Math.round(Y + Math.sin((a / 40) * TAU) * s) + o2, c);
    };
    shape(dim, 1);
    shape(ink, 0);
  }
  if (on) p.glow(X, Y, (ext + 6) * K, C[4], 0.35);
}

function small(p, o, id, spec) {
  const P = padOf(o.family), on = o.pressed, C = fit(o.palette, 8);
  const s = spec || P.small[id], { x: cx, y: cy, r = 0, kind } = s;
  const name = s.plastic || btnPlastic(o);
  let sd, height;
  const dome = (x, y, d) => bevel(d, 0.7) + 0.6 * (1 - Math.min(1, Math.hypot(x - cx, y - cy) / r) ** 2);
  if (kind === "pill") { sd = sdBox(cx - 1.1, cy - 2.2, cx + 1.1, cy + 2.2, 1.1); height = (x, y, d) => bevel(d, 0.6); }
  else if (kind === "mute") { sd = sdBox(cx - 2.4, cy - 0.8, cx + 2.4, cy + 0.8, 0.8); height = (x, y, d) => bevel(d, 0.5); }
  else if (kind === "slant") { sd = sdRot(sdBox(cx - 2.6, cy - 1, cx + 2.6, cy + 1, 1), cx, cy, -0.5); height = (x, y, d) => bevel(d, 0.6); }
  else if (kind === "capture") { sd = sdBox(cx - 1.6, cy - 1.6, cx + 1.6, cy + 1.6, 0.6); height = (x, y, d) => bevel(d, 0.5) - 0.3 * clamp(d / 1.2); }
  else { sd = sdCircle(cx, cy, r); height = dome; }
  const e = Math.max(3, r + 0.5);
  if (on) p.place(p.tx, p.ty + 1);
  piece(p, `small|${id}|${o.family}|${o.colour}|${on}`, sd, height, () => plastic(name, on, C), [cx - e, cy - e, cx + e, cy + e],
    { edge: edges(name, on), shadow: on ? 0 : 1, spec: 0.7, glow: on ? C[5] : 0 });
  const X = Math.round(cx * K), Y = Math.round(cy * K), ic = name === "white" ? hex("#4e5768") : hex("#c4cad6");
  if (kind === "view") for (let i = 0; i <= 4; i++) {
    p.px(X - 3 + i, Y - 3, ic); p.px(X - 3, Y - 3 + i, ic);
    p.px(X - 1 + i, Y - 1, ic); p.px(X - 1 + i, Y + 3, ic); p.px(X - 1, Y - 1 + i, ic); p.px(X + 3, Y - 1 + i, ic);
  }
  if (kind === "menu") for (let i = -2; i <= 2; i++) { p.px(X + i, Y - 2, ic); p.px(X + i, Y, ic); p.px(X + i, Y + 2, ic); }
  if (kind === "minus" || kind === "plus") for (let i = -2; i <= 2; i++) { p.px(X + i, Y, ic); if (kind === "plus") p.px(X, Y + i, ic); }
  if (kind === "capture") for (let a = 0; a < 16; a++) p.px(Math.round(X + Math.cos((a / 16) * TAU) * 2), Math.round(Y + Math.sin((a / 16) * TAU) * 2), hex("#0c0e13"));
  if (kind === "guide" || kind === "home") {
    // A lit ring, as on the real pads when they are on.
    const rr = kind === "guide" ? 7 : Math.round(r * K * 0.55);
    for (let a = 0; a < 48; a++) {
      const x = Math.round(X + Math.cos((a / 48) * TAU) * rr), y = Math.round(Y + Math.sin((a / 48) * TAU) * rr);
      p.px(x, y, on ? WHITE : hex("#dfe6f2"));
      p.light(x, y, on ? C[6] : WHITE, on ? 0.5 : 0.22);
    }
    p.glow(X, Y, (r + 4) * K, on ? C[4] : WHITE, on ? 0.35 : 0.08);
  } else if (on) p.glow(X, Y, 6 * K, C[4], 0.3);
}

/** One part by id, at rest or held: lt rt lb rb body dpad up down left right ls rs a b x y back start guide. */
export function drawPart(p, o, id) {
  const tx = p.tx, ty = p.ty;
  partOf(p, o, id);
  p.place(tx, ty);
}
function partOf(p, o, id) {
  const P = padOf(o.family);
  if (id === "body") return body(p, o);
  if (id === "lt" || id === "rt") return shoulder(p, o, "trigger", id[0]);
  if (id === "lb" || id === "rb") return shoulder(p, o, "bumper", id[0]);
  if (id === "ls" || id === "rs") return stick(p, o, id);
  if (id === "dpad" || ARMS[id]) {
    // A plus-sign D-pad is one piece at rest: its arms only exist alone when held.
    const plus = P.dpad.style !== "arrows";
    if (id === "dpad" ? !plus : plus && !o.pressed) return;
    return dpad(p, o, id);
  }
  if (P.face[id]) return face(p, o, id);
  return small(p, o, id);
}

export const ORDER = ["lt", "rt", "lb", "rb", "body", "dpad", "up", "down", "left", "right", "ls", "rs", "a", "b", "x", "y", "back", "start", "guide"];
/** How far a stick moves at full push, in grid units. */
export const STICK_TRAVEL = 2.6;

// The demo: presses in turn, a trigger pull, both sticks turning.
const DEMO = [["a"], ["rt"], ["left"], ["lb", "y"], ["rs"], ["b"], ["up", "x"], ["start"]];
export function draw(p, t, o) {
  if (o.part !== "all") return drawPart(p, o, o.part);
  const u = t / meta.duration, held = DEMO[Math.floor(u * DEMO.length) % DEMO.length], bx = p.tx, by = p.ty;
  for (const id of ORDER) {
    const on = held.includes(id);
    let dx = 0, dy = 0;
    if (id === "rt" && on) dy = 3 * K;
    if (id === "ls" || id === "rs") {
      const a = u * TAU * (id === "ls" ? 1 : -1);
      dx = Math.round(Math.cos(a) * STICK_TRAVEL * K); dy = Math.round(Math.sin(a) * STICK_TRAVEL * K);
    }
    p.place(bx + dx, by + dy);
    drawPart(p, { ...o, pressed: on }, id);
  }
  p.place(bx, by);
}
