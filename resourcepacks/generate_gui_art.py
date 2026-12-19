"""Regenerates the A86 complete GUI textures + prints the geometry table.

Canon A86: the owner's three full panels (JPEG, opaque, filename
mapping authoritative) REPLACE the overlay-on-vanilla approach. Each
1024x965 source is stretched to the vanilla 176x166 panel (stretch vs
crop FLAG: 1.072 vs 1.060 aspect - stretch distorts y by 1.13%, a crop
would eat ~11px of the drawn border; stretch chosen).

A86.1/A86.2 (owner: crucible/still "scaled down a bit too much", then
"all three still a bit smaller - the lever is the draw size"): the
art's own inventory lattice is tighter than vanilla (measured pitch
17 / 15 / 17.5 vs 18), so the content is scaled by s = 18/pitch and
the texture is PRE-CROPPED to the vanilla 176x166 canvas (owner's
"pre-crop the texture to the 176:166 ratio" option): each source is
center-cropped to (1024/s x 965/s) and resized to exactly 176x166,
and the screen blits it at the exact vanilla bg rect
(leftPos..+176, topPos..+166 - owner's verification: border pixels
at the bg rect edges). The crop transform equals (p-88)*s+88 in
176-space - the SAME transform the menu constants and the widget
rects in AlchemyFurnaceScreenMixin were computed with, so slots and
fills stay locked to the art holes.

FLAG: the crop costs (176*s-176)/2 px from every texture edge, i.e.
it eats into the art's frame (crucible ~5px, forge ~2px per side -
their frames measure 6-14px so they survive; the Still is capped at
s=1.102 with an asymmetric top-heavy crop to spare its 5px bottom
frame, see SIZES/Y_FRAC). The 176-space hole deltas vs vanilla are
printed below (unchanged from A86: they are measured pre-scale).

The script also measures the art's slot holes and inventory lattice and
prints them against vanilla furnace-menu coordinates - the numbers the
custom menus (AbstractAlchemyMenu subclasses) are built from:

    input/fuel/output holes  (luminance-threshold windows, top section)
    inventory grid lattice   (1D edge profiles over the grid band)
    vanilla reference        input c(63.5,24.5) fuel c(63.5,60.5)
                             output c(124,43) cells 16px pitch 18 at
                             x=8+18c, rows y=84/102/120, hotbar y=142

Holes/lattice are measured on a direct 176x166 resize (vanilla-space,
thresholds and deltas identical to the pre-A86.1 table); the shipped
file uses the scaled canvas.

Flame/arrow widget fills are per-machine sized too
(generate_progress_bars.py) - they are drawn into the scaled art's
flame/arrow rects by the renderBg mixin.

Pipeline: Pillow BICUBIC only, key pass (JPEG has no alpha; keys any
magenta introduced by compression), final magenta=0 proof.
"""
import os
from PIL import Image

SRC = r"C:\Users\kurok\AppData\Local\Temp\opencode\a867"
OUT = (r"C:\Games\Minecraft\Mods\dmz-cult-alchemy\src\main\resources"
       r"\assets\dragonminez_cultivation\textures\gui\container")
GUIS = {
    "furnace": ("alchemy_furnace_gui.jpg", 72),
    "blast": ("alchemy_blast_furnace_gui.jpg", 52),
    "smoker": ("alchemy_smoker_gui.jpg", 72),
}
# A86.2 per-machine scales (s = 18/art-pitch): the crop window is
# 1024/s x 965/s resized to the vanilla 176x166 canvas. The Still's
# s is capped at 1.102 (pitch ~16.5, FLAG: 8% under vanilla 18) so
# its thin ~5px frame survives the cut - at s=1.2 the bottom/left/
# right frames were eaten (owner verifies border pixels at the bg
# rect edges). Crucible 18/17 and Forge 18/17.5 keep full s (their
# frames measure 6-14px vs cuts of 5 and 2).
SIZES = {
    "furnace": (186, 176),
    "blast": (181, 171),
    "smoker": (194, 183),
}
# vertical crop position as a fraction of the cut (0.5 = centered);
# the Still's cut is pushed to the top to spare its 5px bottom frame
Y_FRAC = {"furnace": 0.5, "blast": 0.5, "smoker": 0.756}
# side border strips (vanilla-space px) pasted back at natural width
# after the crop: the Still's ~13px warm side border sits inside the
# 8px cut, so cols 0..13 / 163..176 of the un-cropped resize are
# restored over the texture edges (seams land in the grid's side
# margins, which the crop skipped anyway). Crucible/Forge frames
# survive the crop untouched - no strips.
STRIP_X = {"furnace": None, "blast": None, "smoker": (13, 163)}
W, H = 176, 166
VANILLA = {"input": (63.5, 24.5), "fuel": (63.5, 60.5),
           "output": (124.0, 43.0)}


def blobs(mask, w, h, min_px):
    seen = bytearray(w * h)
    out = []
    for i in range(w * h):
        if mask[i] and not seen[i]:
            stack = [i]
            seen[i] = 1
            xs, ys = [], []
            while stack:
                p = stack.pop()
                x, y = p % w, p // w
                xs.append(x)
                ys.append(y)
                for dx in (-1, 0, 1):
                    for dy in (-1, 0, 1):
                        nx, ny = x + dx, y + dy
                        if 0 <= nx < w and 0 <= ny < h:
                            q = ny * w + nx
                            if mask[q] and not seen[q]:
                                seen[q] = 1
                                stack.append(q)
            if len(xs) >= min_px:
                x0, x1, y0, y1 = min(xs), max(xs), min(ys), max(ys)
                out.append(((x0 + x1) / 2, (y0 + y1) / 2,
                            x0, y0, x1, y1, len(xs)))
    return out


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


def edge_positions(profile, thresh):
    out = []
    for i in range(1, len(profile)):
        if abs(profile[i] - profile[i - 1]) >= thresh and (
                not out or i - out[-1] > 3):
            out.append(i)
    return out


print("=== A86 geometry: art vs vanilla furnace menu (176x166 space) ===")
for machine, (file_name, hole_lum) in GUIS.items():
    src = Image.open(os.path.join(SRC, file_name)).convert("RGB")
    src_size = src.size
    # A86.2 shipped: content scaled by s (= SIZES/176) then center-
    # cropped to the vanilla 176x166 canvas; measured: direct resize
    sw, sh = SIZES[machine]
    s_x, s_y = sw / W, sh / H
    cw, ch = round(src_size[0] / s_x), round(src_size[1] / s_y)
    x0 = (src_size[0] - cw) // 2
    y0 = round((src_size[1] - ch) * Y_FRAC[machine])
    art = src.crop((x0, y0, x0 + cw, y0 + ch)).resize((W, H),
                                                      Image.BICUBIC)
    art = art.convert("RGBA")
    art_m = src.resize((W, H), Image.BICUBIC)
    strips = STRIP_X[machine]
    if strips:
        left_w, right_x = strips
        art.paste(art_m.crop((0, 0, left_w, H)), (0, 0))
        art.paste(art_m.crop((right_x, 0, W, H)), (right_x, 0))
    keyed = key_pass(art)
    mag = sum(1 for r, g, b, a in art.getdata()
              if a and r > 240 and g < 40 and b > 240)
    art.save(os.path.join(OUT, f"alchemy_{machine}.png"))
    # frame ring check: warm/gold pixels on the 2px border ring
    apx = art.load()
    ring = []
    for x in range(W):
        ring.append(apx[x, 0]); ring.append(apx[x, H - 1])
    for y in range(H):
        ring.append(apx[0, y]); ring.append(apx[W - 1, y])
    warm = sum(1 for r, g, b, a in ring
               if r > 120 and r - b > 40 and g > 70)
    print(f"-- {machine}: {src_size} crop({cw}x{ch}@{x0},{y0})"
          f"->{W}x{H} s={s_x:.4f} keyed={keyed} magenta={mag}"
          f" frame-ring warm px={warm}/{len(ring)}")
    px = art_m.load()
    lum = [[(px[x, y][0] + px[x, y][1] + px[x, y][2]) // 3
            for x in range(W)] for y in range(H)]
    # holes
    mask = [0] * (W * H)
    for y in range(4, 84):
        for x in range(4, W - 4):
            if lum[y][x] < hole_lum:
                mask[y * W + x] = 1
    holes = []
    for b in blobs(mask, W, H, 60):
        bw, bh = b[4] - b[2] + 1, b[5] - b[3] + 1
        if (10 <= bw <= 36 and 10 <= bh <= 36
                and 0.55 <= bw / bh <= 1.8
                and b[6] >= 0.70 * bw * bh):
            holes.append(b)
    print(f"    raw dark blobs={len(holes)} (pre-filter list)")
    holes.sort(key=lambda b: b[1])
    left = [b for b in holes if b[0] < 95]
    right = [b for b in holes if b[0] >= 95]
    for label, group in (("input/fuel", left), ("output", right)):
        for b in group:
            # nearest vanilla anchor for the delta line
            best = min(VANILLA,
                       key=lambda k: (VANILLA[k][0] - b[0]) ** 2
                       + (VANILLA[k][1] - b[1]) ** 2)
            dx = b[0] - VANILLA[best][0]
            dy = b[1] - VANILLA[best][1]
            print(f"    hole {label}: c=({b[0]:.1f},{b[1]:.1f}) "
                  f"vs vanilla {best} d=({dx:+.1f},{dy:+.1f})")
    # grid lattice
    colprof = [sum(abs(lum[y][x] - lum[y][x - 1]) for y in range(88, 158))
               for x in range(1, W)]
    cols = edge_positions(colprof, 400)
    rowprof = [sum(abs(lum[y][x] - lum[y - 1][x]) for x in range(12, 164))
               for y in range(1, H)]
    rows = edge_positions(rowprof, 500)
    print(f"    grid col edges={cols}")
    print(f"    grid row edges={rows}")
    # A86.2: dominant lattice period on the SHIPPED cropped canvas
    # (autocorrelation of the column-gradient profile - the cell+border
    # pattern repeats every cell pitch; target vanilla 18px)
    W2, H2 = art.size
    sx, sy = W2 / W, H2 / H
    opx = art.load()
    olum = [[(opx[x, y][0] + opx[x, y][1] + opx[x, y][2]) // 3
             for x in range(W2)] for y in range(H2)]
    ocolprof = [sum(abs(olum[y][x] - olum[y][x - 1])
                    for y in range(int(88 * sy), int(140 * sy)))
                for x in range(1, W2)]
    best, best_score = 0, -1
    for lag in range(int(12 * sx), int(24 * sx) + 1):
        score = sum(ocolprof[x] * ocolprof[x + lag]
                    for x in range(len(ocolprof) - lag))
        if score > best_score:
            best_score, best = score, lag
    print(f"    A86.1 shipped lattice: period={best}px "
          f"(vanilla 18, s={sx:.3f}x{sy:.3f})")
print("vanilla: input c(63.5,24.5) fuel c(63.5,60.5) output c(124,43);")
print("cells 16px pitch18 x=8+18c rows y=84/102/120 hotbar y=142")
print("widgets stay vanilla: flame 14x14 @(+56,+36) arrow 24x16 @(+79,+34)")
