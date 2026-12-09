"""Convert a transparent full-body drawing into terminal-cell artwork (Pillow, HPND)."""
import argparse
from pathlib import Path

from PIL import Image

parser = argparse.ArgumentParser()
parser.add_argument("source", type=Path)
parser.add_argument("output", type=Path)
parser.add_argument("columns", type=int)
parser.add_argument("rows", type=int)
parser.add_argument("--mode", choices=("blocks", "braille", "density"), default="blocks")
args = parser.parse_args()
image = Image.open(args.source).convert("RGBA")
image = image.crop(image.getchannel("A").getbbox())
sx, sy = (2, 4) if args.mode == "braille" else (1, 2)
image.thumbnail((args.columns * sx, args.rows * sy), Image.Resampling.LANCZOS)
canvas = Image.new("RGBA", (args.columns * sx, args.rows * sy))
canvas.paste(image, ((canvas.width - image.width) // 2, (canvas.height - image.height) // 2))


def color(pixel, x, y):
    r, g, b, a = pixel
    if a < 98:
        return None
    # Recolor the public-domain silhouette while keeping its original geometry.
    light = (r + 2 * g + b) / 4
    if (x * 2 + y) % 63 in (0, 1, 2):
        return (216, 162, 74)
    if (x + y * 2) % 97 in (0, 1):
        return (168, 62, 68)
    return (int(light * .37), min(255, int(light * 1.10)), int(light * .69))


def ansi(rgb, background=False):
    return "\x1b[" + ("48" if background else "38") + ";2;" + ";".join(map(str, rgb)) + "m"


lines = []
for row in range(args.rows):
    line = []
    previous = None
    for col in range(args.columns):
        pixels = [color(canvas.getpixel((col*sx+x, row*sy+y)), col*sx+x, row*sy+y)
                  for y in range(sy) for x in range(sx)]
        if args.mode == "braille":
            dots = (0, 3, 1, 4, 2, 5, 6, 7)
            mask = sum(1 << dot for dot, pixel in zip(dots, pixels) if pixel)
            glyph, style = (chr(0x2800 + mask), (next(p for p in pixels if p), None)) if mask else (" ", (None, None))
        elif args.mode == "density":
            n = sum(p is not None for p in pixels)
            glyph, style = (" :#"[n], (next((p for p in pixels if p), None), None))
        else:
            upper, lower = pixels
            if upper:
                glyph, style = "▀", (upper, lower)
            elif lower:
                glyph, style = "▄", (lower, None)
            else:
                glyph, style = " ", (None, None)
        if style != previous:
            line.append("\x1b[0m")
            if style[0]:
                line.append(ansi(style[0]))
            if style[1]:
                line.append(ansi(style[1], True))
            previous = style
        line.append(glyph)
    lines.append("".join(line) + "\x1b[0m")
args.output.write_text("\n".join(lines) + "\n")
