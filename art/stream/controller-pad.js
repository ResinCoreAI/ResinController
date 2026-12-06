// SPDX-License-Identifier: AGPL-3.0-only
// Copyright (C) 2026 Puirkle
import { fit, mix, hex, WHITE, clamp, TAU } from "../../core/index.js";

// A game controller seen from above, for a stream overlay: an Xbox-style pad (Nintendo labels on request) or a
// PlayStation-style pad, dark or white plastic. Every moving part is drawn on its own (option `part`) so a host can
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
    family: "xbox", // xbox | playstation | nintendo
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

// ---- the two pads (grid units) ----------------------------------------------------------------------------------
const mirrored = (half) => [...half, ...half.slice(1, -1).reverse().map(([x, y]) => [120 - x, y])];
const flipX = (pts) => pts.map(([x, y]) => [120 - x, y]);
const XBOX = {
  outline: mirrored([[60, 21.5], [52, 21], [44, 19.6], [36, 18.2], [27, 17.6], [19, 18.6], [12.5, 21.6], [7.5, 26], [4.2, 32],
    [2.4, 40], [2, 48], [2.8, 57], [4.6, 66], [7, 75], [9.6, 84], [12.6, 91], [16.6, 95.6], [21.6, 97.2], [26.6, 96.4],
    [31.4, 93.6], [35.6, 89.4], [39.6, 84.4], [44.6, 80.4], [51.6, 78.2], [60, 77.6]]),
  ls: [31, 42], rs: [75, 62], dpad: [45, 62], face: [89, 42], gap: 8.2,
  small: { back: [51, 42, 2.4, "view"], start: [69, 42, 2.4, "menu"], guide: [60, 28.5, 4.4, "guide"] },
  bumper: [[7.5, 27], [10.5, 21], [17.5, 16.2], [27, 14], [37, 14.2], [45, 16.6], [48.4, 19.8], [44, 22.4], [30, 21.4], [16, 24.4], [10.5, 30]],
  trigger: [[13, 18], [15.6, 10.6], [22.4, 6.4], [32, 6], [39.6, 8.6], [43.4, 14], [41, 19.6], [17, 21.4]],
};
const PS = {
  outline: mirrored([[60, 19.6], [50, 19.6], [40, 19.6], [32, 19.2], [24, 18.2], [16, 18.6], [10, 21], [6, 25.6], [3.6, 32],
    [2.2, 40], [2, 48], [2.8, 56], [4.2, 64], [5.8, 72], [7.4, 80], [9.4, 88], [12.4, 94], [16.8, 97.2], [21.8, 97.2],
    [25.8, 94.6], [28.4, 90], [30.6, 84.6], [33.8, 81.2], [40, 79.6], [50, 79], [60, 79]]),
  ls: [42, 62], rs: [78, 62], dpad: [22.6, 43], face: [97.4, 43], gap: 8.2,
  touchpad: [38, 20.4, 82, 44.5],
  middle: mirrored([[60, 44], [37, 44], [33, 46.6], [30.6, 52], [29.6, 60], [29.8, 70], [30.8, 78], [32, 86], [60, 86]]),
  small: { back: [32.4, 27, 0, "create"], start: [87.6, 27, 0, "options"], guide: [60, 66.5, 3, "home"], mute: [60, 72.8, 0, "mute"] },
  bumper: [[7.5, 26], [10.5, 20.6], [17, 16.6], [27, 15.2], [37, 15.6], [40.6, 18.4], [37, 21], [20, 21.2], [12, 25], [10, 29]],
  trigger: [[11.6, 18.4], [14, 11], [20.4, 7], [30, 6.4], [37.4, 8.4], [40.6, 13.6], [38, 19.6], [16, 21.6]],
};
const STICK_R = 7, WELL_R = 9.6;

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

// ---- parts ------------------------------------------------------------------------------------------------------
const pad = (family) => (family === "playstation" ? PS : XBOX);
const plastic = (name, on, C) => (on ? C : PLASTIC[name].map(hex));
const edges = (name, on) => (on ? [hex("#0a1430"), hex("#4f8fe8")] : EDGE[name].map(hex));
const bounds = (pts) => [Math.min(...pts.map((q) => q[0])), Math.min(...pts.map((q) => q[1])), Math.max(...pts.map((q) => q[0])), Math.max(...pts.map((q) => q[1]))];

function body(p, o) {
  const ps = o.family === "playstation", P = pad(o.family), outline = sdCurve(P.outline);
  const wells = [];
  for (const s of [P.ls, P.rs]) wells.push([sdCircle(s[0], s[1], WELL_R), -1.1, 2.6]);
  if (ps) {
    const [cx, cy] = P.dpad;
    wells.push([sdUnion(sdBox(cx - 3.9, cy - 10.6, cx + 3.9, cy + 10.6, 3), sdBox(cx - 10.6, cy - 3.9, cx + 10.6, cy + 3.9, 3)), -0.45, 1.4]);
    const [x0, y0, x1, y1] = P.touchpad;
    wells.push([sdInter(outline, sdBox(x0, y0 - 3, x1, y1, 3.2)), 0.25, 0.9]);
    wells.push([sdInter(outline, sdBox(x0 + 0.8, y0 - 3, x1 - 0.8, y1 - 0.8, 2.6)), -0.08, 1.5]);
  } else wells.push([sdCircle(P.dpad[0], P.dpad[1], 10.4), -0.7, 2.2]);
  for (const [dx, dy] of [[0, -1], [0, 1], [-1, 0], [1, 0]]) wells.push([sdCircle(P.face[0] + dx * P.gap, P.face[1] + dy * P.gap, 4.8), -0.35, 1.2]);
  for (const s of Object.values(P.small)) if (s[2]) wells.push([sdCircle(s[0], s[1], s[2] + 1), -0.3, 0.9]);
  const main = PLASTIC[o.colour].map(hex);
  const mid = ps ? (o.colour === "white" ? PLASTIC.black : PLASTIC.dark.map((c) => c)).map(hex) : main;
  const inMid = ps ? sdCurve(P.middle) : () => -1;
  piece(p, `body|${o.family}|${o.colour}`, outline,
    (x, y, d) => wells.reduce((h, [s, amt, r]) => { const e = s(x, y); return e > 0 ? h + amt * bevel(e, r) : h; }, 1.6 * bevel(d, 7)),
    (x, y) => (inMid(x, y) > 0 ? mid : main), bounds(P.outline), { edge: EDGE[o.colour].map(hex) });
  if (ps) {
    // Light bars down both sides of the touchpad, and the speaker holes below it.
    const [x0, y0, x1, y1] = P.touchpad, C = fit(o.palette, 8);
    for (const gx of [x0 - 0.6, x1 + 0.6]) {
      const X = Math.round(gx * K) - (gx > 60 ? 1 : 0);
      for (let Y = Math.round((y0 + 2) * K); Y < Math.round((y1 - 3) * K); Y++) { p.px(X, Y, C[Y < (y0 + 8) * K ? 7 : 6]); p.light(X, Y, C[5], 0.25); }
      p.glowLine(X, (y0 + 2) * K, X, (y1 - 3) * K, 5, C[4], 0.18);
    }
    for (let r = 0; r < 2; r++) for (let c = 0; c < 6; c++) p.px(Math.round((56.2 + c * 1.5 + (r ? 0.75 : 0)) * K), Math.round((50.5 + r * 1.6) * K), hex(PLASTIC.black[0]));
    small(p, { ...o, pressed: false }, "mute", P.small.mute);
  }
}

function shoulder(p, o, kind, side) {
  const P = pad(o.family), pts = side === "l" ? P[kind] : flipX(P[kind]), on = o.pressed, C = fit(o.palette, 8);
  const sd = sdCurve(pts), b = bounds(pts);
  if (kind === "bumper" && on) p.place(p.tx, p.ty + K);
  piece(p, `${kind}|${side}|${o.family}|${o.colour}|${on}`, sd, (x, y, d) => bevel(d, kind === "bumper" ? 1.2 : 1.6),
    () => plastic(o.colour, on, C), b, { edge: edges(o.colour, on), glow: on ? C[5] : 0 });
  if (on) p.glow(((b[0] + b[2]) / 2) * K, ((b[1] + b[3]) / 2) * K, 16 * K, C[4], 0.28);
}

function stick(p, o, id) {
  const P = pad(o.family), ps = o.family === "playstation", [cx, cy] = P[id], on = o.pressed, C = fit(o.palette, 8);
  const name = ps ? "black" : o.colour === "white" ? "white" : "dark", inner = ps ? 5.4 : 5.0;
  piece(p, `stick|${id}|${o.family}|${o.colour}|${on}`, sdCircle(cx, cy, STICK_R), (x, y, d) => {
    const r = Math.hypot(x - cx, y - cy), a = Math.atan2(y - cy, x - cx);
    const top = r > inner ? 0.35 + (ps ? 0 : 0.14 * Math.max(0, Math.cos(a * 22))) : 0.35 - 0.9 * (1 - (r / inner) ** 2);
    return bevel(d, 1.2) + top;
  }, () => plastic(name, on, C), [cx - STICK_R, cy - STICK_R, cx + STICK_R, cy + STICK_R],
  { edge: edges(name, on), shadow: 3, spec: 0.45, glow: on ? C[5] : 0 });
  if (on) p.glow(cx * K, cy * K, 11 * K, C[4], 0.32);
}

function dpad(p, o, dir) {
  const P = pad(o.family), ps = o.family === "playstation", [cx, cy] = P.dpad, on = o.pressed, C = fit(o.palette, 8);
  const name = ps ? (o.colour === "white" ? "white" : "dark") : o.colour;
  if (dir === "dpad") {
    // The Xbox plus sign, sitting in its dish.
    const plus = sdUnion(sdBox(cx - 2.8, cy - 8.4, cx + 2.8, cy + 8.4, 1.4), sdBox(cx - 8.4, cy - 2.8, cx + 8.4, cy + 2.8, 1.4));
    piece(p, `dpad|${o.family}|${o.colour}`, plus, (x, y, d) => bevel(d, 1) - 0.25 * (1 - Math.min(1, Math.hypot(x - cx, y - cy) / 9)),
      () => PLASTIC[name].map(hex), [cx - 9, cy - 9, cx + 9, cy + 9], { edge: EDGE[name].map(hex), shadow: 2, spec: 0.5 });
    return;
  }
  const [dx, dy] = { up: [0, -1], down: [0, 1], left: [-1, 0], right: [1, 0] }[dir];
  let sd, box;
  if (ps) {
    // Arrow keys: a block with its inner end pointed at the middle.
    const pts = [[-2.6, 3], [-2.6, 9.8], [2.6, 9.8], [2.6, 3], [0, 2.2]].map(([u, v]) => [cx + (dx ? v * dx : u), cy + (dy ? v * dy : u)]);
    sd = sdPoly(pts); box = bounds(pts);
  } else {
    sd = sdMinus(dx ? sdBox(Math.min(cx, cx + dx * 8.4), cy - 2.8, Math.max(cx, cx + dx * 8.4), cy + 2.8, 1.4)
      : sdBox(cx - 2.8, Math.min(cy, cy + dy * 8.4), cx + 2.8, Math.max(cy, cy + dy * 8.4), 1.4), sdCircle(cx, cy, 2.6));
    box = [cx - 9, cy - 9, cx + 9, cy + 9];
  }
  if (on) p.place(p.tx, p.ty + 1);
  piece(p, `arm|${dir}|${o.family}|${o.colour}|${on}`, sd, (x, y, d) => bevel(d, ps ? 0.9 : 1), () => plastic(name, on, C), box,
    { edge: edges(name, on), shadow: on ? 0 : 2, spec: 0.5, glow: on ? C[5] : 0 });
  if (on) p.glow((cx + dx * 6) * K, (cy + dy * 6) * K, 8 * K, C[4], 0.3);
}

function face(p, o, id) {
  const P = pad(o.family), ps = o.family === "playstation", on = o.pressed, C = fit(o.palette, 8);
  const i = ["a", "b", "x", "y"].indexOf(id), [dx, dy] = [[0, 1], [1, 0], [-1, 0], [0, -1]][i];
  const cx = P.face[0] + dx * P.gap, cy = P.face[1] + dy * P.gap, r = 3.9;
  const label = ps ? ["crs", "cir", "sqr", "tri"][i] : o.family === "nintendo" ? ["B", "A", "Y", "X"][i] : ["A", "B", "X", "Y"][i];
  const ink = on ? WHITE : o.family === "nintendo" ? hex("#d6dae4") : hex(LETTER[label]);
  const name = o.colour === "white" ? "black" : "dark";
  if (on) p.place(p.tx, p.ty + 1);
  piece(p, `face|${id}|${o.family}|${o.colour}|${on}`, sdCircle(cx, cy, r), (x, y, d) => bevel(d, 0.9) + 0.8 * (1 - Math.min(1, Math.hypot(x - cx, y - cy) / r) ** 2),
    () => plastic(name, on, C), [cx - r, cy - r, cx + r, cy + r], { edge: edges(name, on), shadow: on ? 0 : 2, spec: 0.8, base: 0.5, glow: on ? C[5] : 0 });
  const X = Math.round(cx * K), Y = Math.round(cy * K), dim = mix(ink, hex("#000000"), 0.45), s = 4;
  if (label.length === 1) {
    p.text(label, X + 1, Y - 4, dim, { scale: 2, align: "center" });
    p.text(label, X, Y - 5, ink, { scale: 2, align: "center" });
  } else {
    const shape = (c, o2) => {
      const L = (a, b, e, f) => p.line(a + o2, b + o2, e + o2, f + o2, c);
      if (label === "tri") { L(X, Y - s, X - s, Y + s - 1); L(X - s, Y + s - 1, X + s, Y + s - 1); L(X + s, Y + s - 1, X, Y - s); }
      if (label === "sqr") { L(X - s + 1, Y - s + 1, X + s - 1, Y - s + 1); L(X + s - 1, Y - s + 1, X + s - 1, Y + s - 1); L(X + s - 1, Y + s - 1, X - s + 1, Y + s - 1); L(X - s + 1, Y + s - 1, X - s + 1, Y - s + 1); }
      if (label === "crs") { L(X - s + 1, Y - s + 1, X + s - 1, Y + s - 1); L(X - s + 1, Y + s - 1, X + s - 1, Y - s + 1); }
      if (label === "cir") for (let a = 0; a < 40; a++) p.px(Math.round(X + Math.cos((a / 40) * TAU) * s) + o2, Math.round(Y + Math.sin((a / 40) * TAU) * s) + o2, c);
    };
    shape(dim, 1);
    shape(ink, 0);
  }
  if (on) p.glow(X, Y, 9 * K, C[4], 0.35);
}

function small(p, o, id, spec) {
  const P = pad(o.family), ps = o.family === "playstation", on = o.pressed, C = fit(o.palette, 8);
  const [cx, cy, r, kind] = spec || P.small[id];
  const name = ps ? (id === "guide" || id === "mute" ? "black" : o.colour) : o.colour === "white" ? "black" : "dark";
  let sd, height;
  if (kind === "create" || kind === "options") { sd = sdBox(cx - 1.1, cy - 2.2, cx + 1.1, cy + 2.2, 1.1); height = (x, y, d) => bevel(d, 0.6); }
  else if (kind === "mute") { sd = sdBox(cx - 2.4, cy - 0.8, cx + 2.4, cy + 0.8, 0.8); height = (x, y, d) => bevel(d, 0.5); }
  else { sd = sdCircle(cx, cy, r); height = (x, y, d) => bevel(d, 0.7) + 0.6 * (1 - Math.min(1, Math.hypot(x - cx, y - cy) / r) ** 2); }
  if (on) p.place(p.tx, p.ty + 1);
  const e = Math.max(3, r + 0.5);
  piece(p, `small|${id}|${o.family}|${o.colour}|${on}`, sd, height, () => plastic(name, on, C), [cx - e, cy - e, cx + e, cy + e],
    { edge: edges(name, on), shadow: on ? 0 : 1, spec: 0.7, glow: on ? C[5] : 0 });
  const X = Math.round(cx * K), Y = Math.round(cy * K), ic = name === "white" ? hex("#4e5768") : hex("#c4cad6");
  if (kind === "view") for (let i = 0; i <= 4; i++) {
    p.px(X - 3 + i, Y - 3, ic); p.px(X - 3, Y - 3 + i, ic);
    p.px(X - 1 + i, Y - 1, ic); p.px(X - 1 + i, Y + 3, ic); p.px(X - 1, Y - 1 + i, ic); p.px(X + 3, Y - 1 + i, ic);
  }
  if (kind === "menu") for (let i = -2; i <= 2; i++) { p.px(X + i, Y - 2, ic); p.px(X + i, Y, ic); p.px(X + i, Y + 2, ic); }
  if (kind === "guide") {
    // The guide button's ring is lit, as on the real pad when it is on.
    for (let a = 0; a < 48; a++) {
      const x = Math.round(X + Math.cos((a / 48) * TAU) * 7), y = Math.round(Y + Math.sin((a / 48) * TAU) * 7);
      p.px(x, y, on ? WHITE : hex("#dfe6f2"));
      p.light(x, y, on ? C[6] : WHITE, on ? 0.5 : 0.22);
    }
    p.glow(X, Y, 8 * K, on ? C[4] : WHITE, on ? 0.35 : 0.08);
  } else if (on) p.glow(X, Y, 6 * K, C[4], 0.3);
}

/** One part by id, at rest or held: lt rt lb rb body dpad up down left right ls rs a b x y back start guide. */
export function drawPart(p, o, id) {
  const tx = p.tx, ty = p.ty;
  partOf(p, o, id);
  p.place(tx, ty);
}
function partOf(p, o, id) {
  if (id === "body") return body(p, o);
  if (id === "lt" || id === "rt") return shoulder(p, o, "trigger", id[0]);
  if (id === "lb" || id === "rb") return shoulder(p, o, "bumper", id[0]);
  if (id === "ls" || id === "rs") return stick(p, o, id);
  if (id === "dpad" || id === "up" || id === "down" || id === "left" || id === "right") {
    // The Xbox plus sign is one piece at rest: its arms only exist alone when held.
    if (id !== "dpad" && o.family !== "playstation" && !o.pressed) return;
    if (id === "dpad" && o.family === "playstation") return;
    return dpad(p, o, id);
  }
  if ("abxy".includes(id) && id.length === 1) return face(p, o, id);
  return small(p, o, id);
}

export const ORDER = ["lt", "rt", "lb", "rb", "body", "dpad", "up", "down", "left", "right", "ls", "rs", "a", "b", "x", "y", "back", "start", "guide"];

// The demo: presses in turn, a trigger pull, the left stick turning.
const DEMO = [["a"], ["rt"], ["left"], ["lb", "y"], ["rs"], ["b"], ["up", "x"], ["start"]];
export function draw(p, t, o) {
  if (o.part !== "all") return drawPart(p, o, o.part);
  const u = t / meta.duration, held = DEMO[Math.floor(u * DEMO.length) % DEMO.length], bx = p.tx, by = p.ty;
  for (const id of ORDER) {
    const on = held.includes(id);
    let dx = 0, dy = 0;
    if (id === "rt" && on) dy = 3 * K;
    if (id === "ls") { dx = Math.round(Math.cos(u * TAU) * 2.2 * K); dy = Math.round(Math.sin(u * TAU) * 2.2 * K); }
    p.place(bx + dx, by + dy);
    drawPart(p, { ...o, pressed: on }, id);
  }
  p.place(bx, by);
}
