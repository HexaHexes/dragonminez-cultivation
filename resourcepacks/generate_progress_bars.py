"""Regenerates the A87 tintable progress-bar widget fills.

Canon A87: C:\\...\\tintable_progress_bars.png - 3 rows, one per machine
(row order verified against the art: each row's arrow style matches its
machine's GUI arrow: swirl=furnace, notched=blast, cloud=smoker; equals
the base grid order furnace/blast/smoker), each row = white flame fill
(left) + white arrow fill (right).

Owner slice spec: 14x14 burn fill + 24x16 arrow fill per row - vanilla's
widget dimensions (only the blit sources swap, see
AlchemyFurnaceScreenMixin).

A86.1/A86.2: the panel texture is content-scaled and pre-cropped to
176x166 (see generate_gui_art.py), and the mixin draws these fills
into the art's flame/arrow rects - so each fill is resized to that
rect's exact size (tight-cropped glyph, BICUBIC). The 14x14 / 24x16
spec stays the SLICE size; the shipped sizes are the dest rects:

    furnace / Spirit Crucible : flame  9x12  arrow 38x12
    blast    / Spirit Forge   : flame  8x12  arrow 29x11
    smoker   / Spirit Still   : flame  8x11  arrow 31x13

A87.1 tint: the fills are white and get BAKED with the per-machine tint
- GUI blits have no tint hook in 1.20.1 (no vertex color on
GuiGraphics.blit), so the shared tint source is mirrored here and in
AlchemyMachineRender (FLAG: two-language constant pair; values listed
below). One tint per machine, consumed by BOTH the block glow quads
(A84/A84.1) and these widget fills.

    furnace / Spirit Crucible : jade   #5AE3C1
    blast    / Spirit Forge   : ember  #FFB347
    smoker   / Spirit Still   : brass  #E9B44C

Pipeline: Pillow BICUBIC downscale to the exact sizes (flag: pipeline
downscale chosen over runtime GPU scaling - crisper and the owner
specified the exact px), key pass, magenta=0 proof, preview.
"""
import os
from PIL import Image

SRC = (r"C:\Users\kurok\AppData\Local\Temp\opencode\a867"
       r"\tintable_progress_bars.png")
OUT = (r"C:\Games\Minecraft\Mods\dmz-cult-alchemy\src\main\resources"
       r"\assets\dragonminez_cultivation\textures\widget")
PREVIEW = r"C:\Users\kurok\AppData\Local\Temp\opencode"

# band y-ranges from the source scan (rows), flame/arrow column split;
# A86.2 dest sizes = the scaled art rects (mixin Layout constants)
ROWS = (("furnace", (8, 278), "5AE3C1", (9, 12), (38, 12)),
        ("blast", (296, 567), "FFB347", (8, 12), (29, 11)),
        ("smoker", (585, 855), "E9B44C", (8, 11), (31, 13)))
SPLIT_X = 271          # flame cells end before x=271, arrow cells after


def key_pass(image):
    px = image.load()
    n = 0
    for y in range(image.size[1]):
        for x in range(image.size[0]):
            r, g, b, a = px[x, y]
            if a and r > 240 and g < 40 and b > 240:
                px[x, y] = (0, 0, 0, 0)
                n += 1
    return n


def tint(image, hex_color):
    r0 = int(hex_color[0:2], 16)
    g0 = int(hex_color[2:4], 16)
    b0 = int(hex_color[4:6], 16)
    px = image.load()
    for y in range(image.size[1]):
        for x in range(image.size[0]):
            r, g, b, a = px[x, y]
            if a:
                px[x, y] = (r * r0 // 255, g * g0 // 255, b * b0 // 255, a)
    return image


def slice_cell(art, box, size):
    """Content bbox inside box -> tight crop -> BICUBIC to size."""
    x0, y0, x1, y1 = box
    cell = art.crop((x0, y0, x1, y1))
    alpha = cell.getchannel("A")
    bb = alpha.getbbox()
    if bb:
        cell = cell.crop(bb)
    return cell.resize(size, Image.BICUBIC)


def magenta(image):
    return sum(1 for r, g, b, a in image.getdata()
               if a and r > 240 and g < 40 and b > 240)


os.makedirs(OUT, exist_ok=True)
art = Image.open(SRC).convert("RGBA")
print(f"source {art.size} mode RGBA")
proof_bad = 0
previews = []
for machine, band, color, fsize, asize in ROWS:
    y0, y1 = band
    flame = slice_cell(art, (0, y0, SPLIT_X, y1 + 1), fsize)
    arrow = slice_cell(art, (SPLIT_X, y0, art.size[0], y1 + 1), asize)
    for name, cell, size in (("flame", flame, fsize),
                             ("arrow", arrow, asize)):
        tint(cell, color)
        key_pass(cell)
        out_path = os.path.join(OUT, f"alchemy_{machine}_{name}.png")
        cell.save(out_path)
        mag = magenta(cell)
        if mag or cell.size != size:
            proof_bad += 1
        print(f"  alchemy_{machine}_{name}.png {cell.size} "
              f"(want {size}) magenta={mag} tint=#{color}")
        previews.append((machine, name, cell))

proof = "PASS" if proof_bad == 0 else f"FAIL({proof_bad})"
print(f"magenta=0 + exact-size proof: {proof}")

# preview: fills on a dark card (fixed tile box = max dest size) at 8x
scale = 8
tile_w, tile_h = 38, 14
card = Image.new("RGB", (tile_w * scale + 40, tile_h * scale * 3 + 40),
                 (30, 30, 34))
i = 0
for machine, name, cell in previews:
    row = i // 2
    col = i % 2
    big = cell.resize((cell.size[0] * scale, cell.size[1] * scale),
                      Image.NEAREST)
    bg = Image.new("RGBA", big.size, (45, 45, 50, 255))
    bg.alpha_composite(big)
    card.paste(bg.convert("RGB"), (10 + col * (tile_w * scale + 15),
                                   10 + row * (tile_h * scale + 12)))
    i += 1
card.save(os.path.join(PREVIEW, "a87_bars_preview.png"))
print("preview: a87_bars_preview.png")
