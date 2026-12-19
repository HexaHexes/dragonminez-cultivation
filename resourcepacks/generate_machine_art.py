"""Regenerates the A84 standalone alchemy machine textures.

Canon A84 (complete machine art, supersedes the vanilla-underlay +
overlay layering) + A84.2/A84.3 (owner-given grids):

    base zip   PineTools.com_2026-12-18_12h05m36s.zip = 3 rows x 6 cols
    glow zip   PineTools.com_2026-12-18_12h06m50s.zip = 3 rows x 6 cols

Rows:    1 alchemy furnace, 2 alchemy blast furnace, 3 alchemy smoker
Columns: front, front lit, sides, sides lit, top, bottom

Glow cells pair 1:1 with base cells (A84.3): the unlit front/sides
cells ship empty (verified: 99% transparent) - those faces get no glow,
and the glow is applied only in the ``_on`` (LIT) models, keeping the
A67 LIT gating.

Pipeline (owner rules): Pillow BICUBIC downscale only, chroma-key only
if the drops are magenta (verified: base 100% opaque, glow neutral gray,
zero source magenta), final key pass, magenta=0 proof on every output.
Glow art ships uncolored (A84.1) - the tint happens at render time.

Outputs land in src/main/resources/assets/.../textures/block/ under the
same names the models already reference; previews and the proof are
written next to this script.  Rerun AFTER changing this script or the
zips, then rerun resourcepacks/generate.ps1 (HD packs) and commit both.
"""
import os
import tempfile
import zipfile
from PIL import Image

REPO = r"C:\Games\Minecraft\Mods\dmz-cult-alchemy"
TEX = os.path.join(REPO, "src", "main", "resources", "assets",
                   "dragonminez_cultivation", "textures", "block")
BASE_ZIP = r"C:\Users\kurok\Downloads\PineTools.com_2026-12-18_12h05m36s.zip"
GLOW_ZIP = r"C:\Users\kurok\Downloads\PineTools.com_2026-12-18_12h06m50s.zip"
PREVIEW_DIR = r"C:\Users\kurok\AppData\Local\Temp\opencode"

ROWS = ("furnace", "blast", "smoker")
# A84.2 columns -> shipped texture names (kept from the A67 naming).
BASE_COLS = {1: "front", 2: "front_on", 3: "side", 4: "side_on",
             5: "top", 6: "bottom"}
# A84.3: glow names only exist for faces the _on models carry.
GLOW_COLS = {2: "front_glow", 4: "side_glow", 5: "top_glow",
             6: "bottom_glow"}
SIZE = (32, 32)


def key_pass(image, label, report):
    """Alpha-out magenta key pixels if any survived (post-resize proof)."""
    count = 0
    px = image.load()
    for y in range(image.size[1]):
        for x in range(image.size[0]):
            r, g, b, a = px[x, y]
            if a and r > 240 and g < 40 and b > 240:
                px[x, y] = (0, 0, 0, 0)
                count += 1
    report.append(f"{label}: keyed={count}")
    return image


def source_magenta(image):
    return sum(1 for r, g, b, a in image.getdata()
               if a and r > 240 and g < 40 and b > 240)


def process(zip_path, cols, report):
    """Extract one grid zip and emit its non-skipped cells at 32x32."""
    written = {}
    with tempfile.TemporaryDirectory() as tmp:
        with zipfile.ZipFile(zip_path) as z:
            z.extractall(tmp)
        for root, _, files in os.walk(tmp):
            for name in files:
                if not name.endswith(".png"):
                    continue
                # PineTools splits: row-N-column-M.png
                parts = name[:-4].split("-")
                row, col = int(parts[1]), int(parts[3])
                face = cols.get(col)
                if face is None:
                    continue
                image = Image.open(os.path.join(root, name)).convert("RGBA")
                src_mag = source_magenta(image)
                out = image.resize(SIZE, Image.BICUBIC)
                out = key_pass(out, f"{ROWS[row-1]}_{face}", report)
                file_name = f"alchemy_{ROWS[row-1]}_{face}.png"
                out.save(os.path.join(TEX, file_name))
                report.append(f"{file_name}: {image.size}->{SIZE} "
                              f"src_magenta={src_mag}")
                written[(row, col)] = out
    return written


report = []
os.makedirs(TEX, exist_ok=True)
base = process(BASE_ZIP, BASE_COLS, report)
glow = process(GLOW_ZIP, GLOW_COLS, report)
print(f"base cells: {len(base)}/18  glow cells: {len(glow)}/18 "
      f"(A84.3 empties at cols 1/3 are not emitted)")

# ---- proofs -------------------------------------------------------------
proof_bad = 0
for row in range(1, 4):
    for col, face in list(BASE_COLS.items()) + [
            (c, f) for c, f in GLOW_COLS.items()]:
        path = os.path.join(TEX, f"alchemy_{ROWS[row-1]}_{face}.png")
        if not os.path.exists(path):
            continue
        image = Image.open(path).convert("RGBA")
        if image.size != SIZE:
            print("WRONG SIZE", path, image.size)
            proof_bad += 1
        mag = source_magenta(image)
        if mag:
            print("MAGENTA", path, mag)
            proof_bad += 1
print(f"magenta=0 proof across shipped files: "
      f"{'PASS' if proof_bad == 0 else 'FAIL ' + str(proof_bad)}")

# ---- preview: lit face = base + glow (tint preview in spirit indigo) ----
TINT = (92, 78, 240)  # A84.1 recommendation preview: spirit realm-1


def tinted(glow, color):
    out = glow.copy()
    px = out.load()
    for y in range(out.size[1]):
        for x in range(out.size[0]):
            r, g, b, a = px[x, y]
            if a:
                px[x, y] = (r * color[0] // 255, g * color[1] // 255,
                            b * color[2] // 255, a)
    return out


cell = 128
sheet = Image.new("RGB", (6 * cell + 8, 3 * (cell + 30) + 8), (35, 35, 40))
from PIL import ImageDraw
dr = ImageDraw.Draw(sheet)
for row in range(1, 4):
    for col in range(1, 7):
        base_img = base[(row, col)]
        comp = base_img.copy()
        label = f"{ROWS[row-1]} {BASE_COLS[col]}"
        if (row, col) in glow:
            comp = Image.alpha_composite(comp,
                                         tinted(glow[(row, col)], TINT))
            label += " +glow"
        comp = comp.resize((cell - 8, cell - 8), Image.NEAREST)
        sheet.paste(comp, ((col - 1) * cell + 4, (row - 1) * (cell + 30) + 4))
        dr.text(((col - 1) * cell + 6, (row - 1) * (cell + 30) + cell - 12),
                label, fill=(255, 255, 0))
sheet.save(os.path.join(PREVIEW_DIR, "a84_preview.png"))
print("preview: a84_preview.png")

for line in report:
    print(line)
