// Writes res/drawable-<density>/mascot.png from mobile/assets/mascot.png.
// The largest use is 230dp (welcome page), so mdpi is 230 px and the others scale from it.
// Run from the repository root: node android/tools/mascot-densities.mjs
import { readFileSync, writeFileSync, mkdirSync } from 'node:fs';
import { createRequire } from 'node:module';
const { PNG } = createRequire(import.meta.url)('../../mobile/node_modules/pngjs');

const src = PNG.sync.read(readFileSync('mobile/assets/mascot.png'));
const densities = { mdpi: 1, hdpi: 1.5, xhdpi: 2, xxhdpi: 3, xxxhdpi: 4 };

function resize(size) {
  const dst = new PNG({ width: size, height: size });
  const scale = src.width / size;
  for (let y = 0; y < size; y++) {
    for (let x = 0; x < size; x++) {
      // Area average with premultiplied alpha, so transparent edges stay clean.
      let r = 0, g = 0, b = 0, a = 0, n = 0;
      const x0 = Math.floor(x * scale), x1 = Math.floor((x + 1) * scale);
      const y0 = Math.floor(y * scale), y1 = Math.floor((y + 1) * scale);
      for (let sy = y0; sy < y1; sy++) {
        for (let sx = x0; sx < x1; sx++) {
          const i = (sy * src.width + sx) * 4;
          const al = src.data[i + 3];
          r += src.data[i] * al; g += src.data[i + 1] * al; b += src.data[i + 2] * al; a += al; n++;
        }
      }
      const o = (y * size + x) * 4;
      dst.data[o] = a ? Math.round(r / a) : 0;
      dst.data[o + 1] = a ? Math.round(g / a) : 0;
      dst.data[o + 2] = a ? Math.round(b / a) : 0;
      dst.data[o + 3] = Math.round(a / n);
    }
  }
  return PNG.sync.write(dst);
}

for (const [name, factor] of Object.entries(densities)) {
  const dir = `android/app/src/main/res/drawable-${name}`;
  mkdirSync(dir, { recursive: true });
  writeFileSync(`${dir}/mascot.png`, resize(Math.round(230 * factor)));
}
console.log('Wrote mascot.png for', Object.keys(densities).join(', '));
