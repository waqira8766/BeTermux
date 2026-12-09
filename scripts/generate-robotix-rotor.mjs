// The approved preview is the geometry and palette source for the shell renderer.
import { readFileSync, writeFileSync } from 'node:fs';
import { runInNewContext } from 'node:vm';

const preview = readFileSync(new URL('../docs/previews/robotix-startup.html', import.meta.url), 'utf8');
function section(start, end) {
  const first = preview.indexOf(start);
  const last = preview.indexOf(end, first);
  if (first < 0 || last < 0) throw new Error('The approved preview renderer could not be found');
  return preview.slice(first, last);
}
const raster = section('function renderRotor(angle)', '  // Group adjacent')
  .replace('const [columns, rows] = artGrid();', '')
  .replace('Math.sin(angle * 1.4)', 'Math.sin((fixed ? finalPose : angle) * 1.4)')
  .replace('Math.cos(angle * 1.05)', 'Math.cos((fixed ? finalPose : angle) * 1.05)');
const script = [
  section('const glyphs = ', 'const frameTime ='),
  section('const finalPose =', 'let frame ='),
  section('const letters =', "byId('wordmark')"),
  section('function normalize(', 'function artGrid()'),
  raster + "return Array.from(shades, value => value || ' ').join(''); }",
  "({ frame: (angle, columns, rows, fixed = false) => renderRotor(angle, columns, rows, fixed), letters, finalPose })"
].join('\n').replace('function renderRotor(angle)', 'function renderRotor(angle, columns, rows, fixed)');
const {frame, letters, finalPose} = runInNewContext(script);

const output = [];
for (let row = 0; row < 3; row++) {
  const glyphs = Array.from('ROBOTIX', letter =>
    Array.from(letters[letter][row * 2], (top, column) =>
      [' ', '▄', '▀', '█'][Number(top) * 2 + Number(letters[letter][row * 2 + 1][column])]
    ).join('')).join('  ');
  output.push(`word ${row}|${glyphs.trimEnd()}`);
}
const loop = [];
const count = 18;
for (const [columns, rows] of [[68, 29], [54, 23], [46, 18], [40, 15], [34, 12], [26, 9], [22, 7]]) {
  for (let i = 0; i < 16; i++) {
    const pixels = frame(finalPose + Math.PI * 2 * i / 16, columns, rows, true);
    for (let row = 0; row < rows; row++) {
      loop.push(`${columns}|${pixels.slice(row * columns, (row + 1) * columns).trimEnd()}`);
    }
  }
  for (let i = 0; i < count; i++) {
    const progress = i / (count - 1);
    const angle = finalPose - Math.PI * 2 * 1.15 * (1 - progress) ** 2;
    const pixels = frame(angle, columns, rows);
    for (let row = 0; row < rows; row++) {
      const line = pixels.slice(row * columns, (row + 1) * columns).trimEnd();
      output.push(`${columns} ${i} ${row}|${line}`);
    }
  }
}
writeFileSync(new URL('../app/src/main/assets/robotix/rotor.frames', import.meta.url), output.join('\n') + '\n');
writeFileSync(new URL('../terminal-view/src/main/assets/robotix/rotor-loop.frames', import.meta.url), loop.join('\n') + '\n');
