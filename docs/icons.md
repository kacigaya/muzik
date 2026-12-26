# Icons

## Origin

The app's own solid set replaced Material Symbols Rounded in December 2026. The user chose the solid look ("C") over a line set and a duo-tone set. The soft corners follow Material 3 Expressive and the Library cookies (`MaterialShapes.Sunny`, `Cookie4Sided`). The round line ends follow the round terminals of Allo, which labels use at weight 600.

## Rules

All values are in viewBox units. One unit is 1dp at 24dp.

- Canvas: 24 by 24. Live area: 2 to 22. Nothing may cross 22, including round caps.
- View: straight on.
- Construction: one filled path per icon (`fillType="evenOdd"`, white, tinted by Compose). Objects with a body are solid shapes, and their details are cut out. Objects with no body (arrows, plus, close, repeat, shuffle, tray, lists) are lines outlined at weight `W`.
- Weight: lines `W`, round caps and round joins. Outline twins use a 2.2 wall.
- Corners: every solid is softened. Small parts use 0.6 to 0.8. Polygons such as play and skip use 1.2 to 1.6. Containers use 3.2 to 3.5. The gear uses 1.1.
- Cut-outs: `CUT` wide, round ends. A cut through a body keeps at least 1.4 of wall on each side.
- Separate pieces: at least `GAP` apart, for example the bell and its clapper, or a list line and a badge.
- Modifiers: a badge sits in the bottom-right corner, at x 14 to 21.5 and y 14 to 22. Plus is `M17.5 15V21M14.5 18H20.5`. Play is the triangle (14.5,14) (14.5,22) (21.5,18). A badge on a filled container is cut out instead, as in `playlist_add`.
- Tones: one color. There is no secondary tone.
- Signature: soft solid silhouettes. The note (round head, stem, angled flag) is the logo's note and repeats in `music_note`, `library_music`, `queue_music`, and `lyrics`.

## Pipeline

Run the pipeline with Node in a temp folder: `npm i paper paperjs-offset svgpath`. Each icon is `{ solid, lines, cuts, cutLines, mirror }`, and `vector(icon)` returns its `res/drawable` XML.

```js
import paper from 'paper';
import { PaperOffset } from 'paperjs-offset';
import svgpath from 'svgpath';

paper.setup(new paper.Size(24, 24));
const W = 2.4, CUT = 1.8, GAP = 1.6;
const P = d => new paper.CompoundPath({ pathData: d, insert: false });
const off = (p, d) => PaperOffset.offset(p, d, { join: 'round', insert: false });
const soft = (p, r = 0.75) => off(off(off(off(p, r), -r), -r), r);
const line = (d, w = W) => PaperOffset.offsetStroke(P(d), w / 2, { cap: 'round', join: 'round', insert: false });
const circle = (x, y, r) => new paper.Path.Circle({ center: [x, y], radius: r, insert: false });
const rect = (x, y, w, h, r) => new paper.Path.Rectangle({ point: [x, y], size: [w, h], radius: r, insert: false });
const poly = (pts, r) => soft(new paper.Path({ segments: pts, closed: true, insert: false }), r);
const union = a => a.reduce((s, p) => s.unite(p));

function build({ solid = [], lines = [], cuts = [], cutLines = [] }) {
  let s = union([...solid, ...lines.map(d => line(d))]);
  const holes = [...cuts, ...cutLines.map(d => line(d, CUT))];
  if (holes.length) s = s.subtract(union(holes));
  return s;
}

const r2 = d => svgpath(d).round(2).toString();
function vector(i) {
  return `<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24"${i.mirror ? '\n    android:autoMirrored="true"' : ''}>
    <path
        android:fillColor="@android:color/white"
        android:fillType="evenOdd"
        android:pathData="${r2(build(i).pathData)}" />
</vector>
`;
}
```

## Shared parts

```js
const note = (x, y, k) => {
  const t = (a, b) => [x + k * a, y + k * b];
  return union([circle(...t(0, 0), 2.9 * k), line(`M${t(2.1, 0)}V${t(0, -8.6)[1]}L${t(5.4, -6.9)}`, W * k)]);
};
const list = ['M4 6H18', 'M4 10.5H18', 'M4 15H11'];
const tray = 'M4.5 15.5V17.5A2.5 2.5 0 0 0 7 20H17A2.5 2.5 0 0 0 19.5 17.5V15.5';
const playlistFrame = () => [rect(7.5, 2.5, 14, 14, 3.2), line('M3 7.5V18A3 3 0 0 0 6 21H16.5')];
const heartShape = () => {
  const s = 10, sq = new paper.Path.Rectangle({ point: [0, 0], size: [s, s], insert: false });
  sq.rotate(45, [s / 2, s / 2]);
  const b = sq.bounds;
  const h = soft(union([sq, circle((b.left + b.center.x) / 2, (b.top + b.center.y) / 2, s / 2),
    circle((b.right + b.center.x) / 2, (b.top + b.center.y) / 2, s / 2)]), 0.6);
  h.fitBounds(new paper.Rectangle(2.5, 3.5, 19, 17));
  return h;
};
const bell = () => union([
  poly([[5, 17], [6.5, 15.3], [6.5, 10.5], [17.5, 10.5], [17.5, 15.3], [19, 17]], 0.8),
  circle(12, 10.5, 5.5),
  rect(10.6, 3, 2.8, 3, 1.4),
]).subtract(rect(0, 17.6, 24, 7, 0));
const clapper = () => rect(9.5, 19.3, 5, 2.4, 1.2);
```

The note in `music_note` is drawn at full size: head `circle(8.5, 17, 4)`, line `M11.7 17V4L18 7.2`. Note cut-outs use `note(x, y, 0.85)`. `queue_music` uses `note(15.4, 18.6, 1)` beside shortened lines `M4 6H20`, `M4 10.5H13`, `M4 15H11`.

## Sizes

- Most icons show at 24dp: navigation, top bars, list rows, menus, and buttons.
- `add` and `remove` show at 18dp, and `info` and `timer` at 20dp, in the lyrics offset bar and settings notes. The 1.8 cut is about 1.4px at 18dp.
- `music_note` also shows at 40dp and 56dp in empty states, and `queue_music` at 28dp. They scale from the 24dp drawing, because a solid shape has no line weight to thin out.

## Logo

The logo is the original outline note, made bolder: `M4,18a4,4 0,1 0,8 0a4,4 0,1 0,-8 0M12,18V2l7,4`, stroke 3.5 (was 2.75), round caps and joins. The user kept this mark instead of a cookie or a play-flag note.

- `ic_logo`: 24 by 24, translated 0.5 on x to center it. It is the media notification's small icon and the mark in the app.
- `ic_launcher_foreground`: 108 by 108, scale 2.6, translate (24.1, 22.8), color `#FAFAF9` on `launcher_background` `#1C1917`. This keeps the note head inside the adaptive icon's 66dp safe circle. It is also the monochrome layer.
- `assets/logo.svg` (the website favicon and header) and `logo()` in `tools/readme-art.py` use the same stroke.

## Decisions

- One drawing per icon. Filled shapes keep their weight when scaled, so the 40dp and 56dp note needs no own drawing.
- `favorite_outline` and `notifications_outline` stay as outline twins. They show the off state (not liked, not followed) next to the solid on state.
- `lyrics` is a speech bubble with a note. A drawing of plain text lines looked too much like `queue_music` in the player's bottom row.
- Lint's `VectorPath` check flags paths over about 1,000 characters (the old 2.0 icons raised no warning). `soft()` on a boolean result of curves can make 3,000 or more. `bedtime` has only convex tips, so it uses `off(off(shape, -0.6), 0.6)`, which keeps it at 420 characters. `path.simplify()` was tried and bent the curves.
- `refresh` is two lines: the arc `M20 12A8 8 0 1 1 18.78 7.76` and the arrow corner `M20 3.4V7.8H15.6`. Play shows it after a playback failure.
- `contrast` (System theme), `light_mode`, and `bedtime` (Dark theme) appear together in the theme picker. `contrast` is a disc with its right half cut out and a 2.2 wall. `light_mode` is a disc of radius 4.6 and eight rays.
- `palette` is a hand-written path with four holes. `soft()` made its path 2,400 characters long.
- `expand_more` is `chevron_right` turned down and centered, because kit rotates it by 180 degrees when a menu or a row opens.
- `settings` is a soft 8-tooth gear. Narrow teeth read as a sprocket at 24dp.
- `add_to_queue` (list and plus), `queue_play_next` (list and play), and `playlist_add` (playlist frame and plus) must stay different, because they appear together in the song menu.
- `arrow_back` and `queue_music` keep `autoMirrored`, as the Material icons they replaced had it.
- File names keep their Material names (`ic_ios_share`, `ic_bedtime`), so no code changed.

## Neighbors

To check new icons, render them beside `home`, `library_music`, and `favorite`.
