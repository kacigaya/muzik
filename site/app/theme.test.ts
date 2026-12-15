import assert from "node:assert/strict";
import { test } from "node:test";
import { TRACKS, contrast, rootStyle, scheme, spring } from "./theme.ts";

test("every song keeps 4.5:1 text contrast in both themes", () => {
  for (const t of TRACKS) {
    for (const dark of [false, true]) {
      const s = scheme(t.seed, dark);
      assert.ok(contrast(s.onPrimary, s.primary) >= 4.5, `${t.title} primary, dark=${dark}`);
      assert.ok(contrast(s.onContainer, s.container) >= 4.5, `${t.title} container, dark=${dark}`);
    }
  }
});

test("a bouncy spring overshoots and a critically damped one does not", () => {
  const values = (curve: string) => curve.slice(7, -1).split(", ").map(Number);
  const bouncy = values(spring(0.6, 800)[0]);
  const flat = values(spring(1, 1600)[0]);
  assert.ok(Math.max(...bouncy) > 1);
  assert.ok(Math.max(...flat) <= 1);
  assert.equal(bouncy.at(-1), 1);
  assert.equal(flat[0], 0);
});

test("the root style sets the springs and the first song's colors for both themes", () => {
  const css = rootStyle();
  for (const name of ["--fs:", "--ds-ms:", "--de:", "--sp:", "--dpc:"]) assert.ok(css.includes(name), name);
  assert.match(css, /@media \(prefers-color-scheme: dark\)/);
});
