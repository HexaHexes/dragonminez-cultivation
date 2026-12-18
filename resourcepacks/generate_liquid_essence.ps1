<#
.SYNOPSIS
    Converts the owner's Liquid Essence art drop into shipped item textures.

.DESCRIPTION
    Canon A62: ONE liquid_essence item whose model predicate on the
    source_species stamp picks among eight per-crop art pairs. The owner
    drop (PineTools split) is a 4x4 sheet of 256x256 cells exported as
    row-{1..4}-column-{1..4}.png:

        ODD column  = the flat fill  -> layer0 (tinted by the realm colour)
        EVEN column = the white line -> layer1 (tinted by the grade colour)

    (verified: each odd/even pair is the SAME silhouette in fill vs
    lineart form - the old 2-file zip in Downloads held exactly cell 1
    as fill + lineart, so the pairing runs HORIZONTALLY, one crop per
    column PAIR, not per row as an earlier note assumed.)

    Per cell: chroma-key at the SOURCE (the house key
    R>150 && B>150 && G<((R+B)/2-40)), premultiplied Pillow BICUBIC
    downscale 256 -> 32 (premultiplied so the black-transparent pixels
    of the source cannot bleed a dark halo into the edges; GDI+
    point-sampling would destroy the sparse lineart), then the final
    key pass and a magenta=0 verification on the written file.

    >>> CROP MAPPING - ASSUMED, FLAGGED FOR OWNER VETO <<<
    The sheet carries no labels, so the crop each column pair shows was
    inferred VISUALLY (the brief: each pair should match its crop).
    Reading order of the sheet is NOT the canon crop order - the visual
    reading wins where it contradicts it:

        r1c1/c2  plain teardrop      -> zenkai_lotus   (medium: also the
               cell the owner's first, incomplete 2-file export held,
               which reads as "crop 1" = canon list order too)
        r1c3/c4  drop hanging on a stem -> katchin_sprout (medium: sprout)
        r2c1/c2  teardrop with swirl -> aura_lily       (LOW: leftover)
        r2c3/c4  round bubble        -> kaioshin_fruit  (medium-high: fruit)
        r3c1/c2  two droplets        -> namek_moss      (LOW: leftover clump)
        r3c3/c4  flame               -> meteor_flower   (HIGH: fire)
        r4c1/c2  leaf                -> hermit_fern     (HIGH: leaf)
        r4c3/c4  bulb/root with swirl-> oozaru_root     (medium-high: tuber)

    The three LOW/medium leftovers (zenkai_lotus / aura_lily / namek_moss)
    are the arbitrary part of the assignment. Veto = edit the $CropByCell
    table below and rerun; nothing else reads this mapping.

    Outputs (32x32, house size, A8 naming):

        textures/item/liquid_essence_<crop>_base.png     (layer0)
        textures/item/liquid_essence_<crop>_overlay.png  (layer1)

    plus the loader's never-shown fallback:

        textures/item/source_placeholder.png

    RERUN AFTER A NEW OWNER DROP:  powershell -ExecutionPolicy Bypass
    -File resourcepacks/generate_liquid_essence.ps1
    then rerun resourcepacks/generate.ps1 so the HD packs pick the
    textures up (generate.ps1 stays the source of truth for the packs).

.NOTES
    Pillow (not GDI+) because the source is 256x256 with sparse thin
    lineart - a point-sample downscale destroys it. Owner drop location
    is a parameter so a re-drop elsewhere needs only -SourceDir.
#>
[CmdletBinding()]
param(
    [string]$SourceDir = 'C:\Users\kurok\AppData\Local\Temp\opencode\medicinal-art\PineTools.com_files'
)

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$outDir = Join-Path $repoRoot 'src/main/resources/assets/dragonminez_cultivation/textures/item'
if (-not (Test-Path $SourceDir)) {
    throw "owner art not found: $SourceDir"
}
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

# cell (row, fill-column) -> crop species. See the header for confidence.
$CropByCell = @(
    @{ Row = 1; Col = 1; Species = 'zenkai_lotus'   }
    @{ Row = 1; Col = 3; Species = 'katchin_sprout' }
    @{ Row = 2; Col = 1; Species = 'aura_lily'      }
    @{ Row = 2; Col = 3; Species = 'kaioshin_fruit' }
    @{ Row = 3; Col = 1; Species = 'namek_moss'     }
    @{ Row = 3; Col = 3; Species = 'meteor_flower'  }
    @{ Row = 4; Col = 1; Species = 'hermit_fern'    }
    @{ Row = 4; Col = 3; Species = 'oozaru_root'    }
)

$magentaKey = @'
import sys, os
from PIL import Image

SOURCE_DIR, OUT_DIR = sys.argv[1], sys.argv[2]
CELLS = [(1, 1, "zenkai_lotus"), (1, 3, "katchin_sprout"),
         (2, 1, "aura_lily"), (2, 3, "kaioshin_fruit"),
         (3, 1, "namek_moss"), (3, 3, "meteor_flower"),
         (4, 1, "hermit_fern"), (4, 3, "oozaru_root")]

def is_magenta(r, g, b):
    # house chroma key, evaluated on the source (and again on the result)
    return r > 150 and b > 150 and g < ((r + b) / 2 - 40)

def key_source(im):
    im = im.convert("RGBA")
    px = im.load()
    keyed = 0
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if a and is_magenta(r, g, b):
                px[x, y] = (r, g, b, 0)
                keyed += 1
    return im, keyed

def downscale(im, size=32):
    # premultiply -> BICUBIC -> unpremultiply: the source's transparent
    # pixels are RGB(0,0,0), a plain resize would bleed a dark halo.
    im = im.convert("RGBA")
    px = im.load()
    pm = Image.new("RGBA", im.size)
    pmp = pm.load()
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            pmp[x, y] = (r * a // 255, g * a // 255, b * a // 255, a)
    small = pm.resize((size, size), Image.BICUBIC)
    sp = small.load()
    out = Image.new("RGBA", (size, size))
    op = out.load()
    for y in range(size):
        for x in range(size):
            r, g, b, a = sp[x, y]
            if a == 0:
                op[x, y] = (0, 0, 0, 0)
            else:
                op[x, y] = (min(255, r * 255 // a), min(255, g * 255 // a),
                            min(255, b * 255 // a), a)
    return out

def final_key(im):
    px = im.load()
    keyed = 0
    for y in range(im.height):
        for x in range(im.width):
            r, g, b, a = px[x, y]
            if a and is_magenta(r, g, b):
                px[x, y] = (r, g, b, 0)
                keyed += 1
    return im, keyed

written = []
source_keyed = 0
for row, col, species in CELLS:
    base_src = os.path.join(SOURCE_DIR, f"row-{row}-column-{col}.png")
    over_src = os.path.join(SOURCE_DIR, f"row-{row}-column-{col + 1}.png")
    for src, suffix in ((base_src, "base"), (over_src, "overlay")):
        if not os.path.exists(src):
            raise SystemExit(f"missing cell art: {src}")
        im, keyed = key_source(Image.open(src))
        source_keyed += keyed
        small, tail = final_key(downscale(im))
        if small.size != (32, 32):
            raise SystemExit(f"{species}_{suffix}: not 32x32")
        dest = os.path.join(OUT_DIR, f"liquid_essence_{species}_{suffix}.png")
        small.save(dest)
        # proof, not a tautology: re-read the bytes we just wrote.
        check = Image.open(dest).convert("RGBA")
        magenta = 0
        cpx = check.load()
        for y in range(check.height):
            for x in range(check.width):
                r, g, b, a = cpx[x, y]
                if a and is_magenta(r, g, b):
                    magenta += 1
        if magenta:
            raise SystemExit(f"{species}_{suffix}: {magenta} magenta pixels on disk")
        if check.size != (32, 32):
            raise SystemExit(f"{species}_{suffix}: written file not 32x32")
        written.append(dest)

# The source_layers loader's substitution target: referenced only when a
# texture's owning mod is absent, so it must simply EXIST. Neutral grey,
# never shown (the rows that would use it are gated away).
placeholder = Image.new("RGBA", (32, 32), (128, 128, 128, 255))
dest = os.path.join(OUT_DIR, "source_placeholder.png")
placeholder.save(dest)
written.append(dest)

print(f"magenta pixels keyed at source: {source_keyed}")
print(f"wrote {len(written)} files:")
for path in written:
    print("  " + os.path.relpath(path, OUT_DIR))
print("verify: magenta=0 on every output (re-read from disk after write)")
'@

$pyFile = Join-Path $env:TEMP 'dmz_liquid_essence_art.py'
[System.IO.File]::WriteAllText($pyFile, $magentaKey, (New-Object System.Text.UTF8Encoding($false)))
python $pyFile $SourceDir $outDir
if ($LASTEXITCODE -ne 0) {
    throw "art conversion failed (exit $LASTEXITCODE)"
}
Remove-Item $pyFile
Write-Output "done: rerun resourcepacks/generate.ps1 next."
