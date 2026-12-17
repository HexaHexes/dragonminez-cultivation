<#
.SYNOPSIS
    Regenerates the optional HD resource packs in this folder.

.DESCRIPTION
    Nearest-neighbor upscales every texture under
    src/main/resources/assets/dragonminez_cultivation/textures/** (32x32
    sources) into two folder resource packs:

        resourcepacks/dragonminez_cultivation-64x/   (x2 -> 64x64)
        resourcepacks/dragonminez_cultivation-128x/  (x4 -> 128x128)

    Pixel doubling only - InterpolationMode.NearestNeighbor + PixelOffsetMode.Half,
    so the upscaled art stays crisp (no blur). Each pack is rewritten from
    scratch (old asset trees are deleted first), and pack.mcmeta is written
    with pack_format 15 (Minecraft 1.20.1).

    *** RERUN AFTER TEXTURE CHANGES ***
    Whenever new/changed textures land in src/main/resources/.../textures
    (e.g. beast-core art arriving on a parallel branch), rerun this script
    and commit the refreshed pack contents:

        powershell -ExecutionPolicy Bypass -File resourcepacks/generate.ps1

    This script is the source of truth for the pack CONTENTS; it does not
    zip. The forge node's build (build.forge.gradle, zipEmbeddedPack-* tasks)
    zips these folders into the jar under optional_resourcepacks/ - a path FML
    ignores, so only assets/ and data/ load from the jar - and the mod serves
    them to the Resource Packs menu straight from that jar entry: the player
    toggles them there, and no file ever lands in their resourcepacks/ folder.
    Nothing here needs a zip step; rerun after texture changes and commit the
    folders.

.NOTES
    Pipeline note: generation is deliberately uniform from the SHIPPED 32x32
    textures. Higher-resolution originals (e.g. the owner's 416x pouch/oil
    art) would yield sharper results if ever wired in as an alternative
    source - not done here to keep one simple, re-runnable pipeline.
#>
[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

# resourcepacks/ -> repo root
$repoRoot    = Split-Path -Parent $PSScriptRoot
$srcTextures = Join-Path $repoRoot 'src/main/resources/assets/dragonminez_cultivation/textures'

if (-not (Test-Path $srcTextures)) {
    throw "Source texture folder not found: $srcTextures"
}

$packs = @(
    @{ Dir = 'dragonminez_cultivation-64x';   Scale = 2; Desc = 'Cultivation textures (64x)'  }
    @{ Dir = 'dragonminez_cultivation-128x';  Scale = 4; Desc = 'Cultivation textures (128x)' }
)

$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

foreach ($pack in $packs) {
    $packRoot   = Join-Path $PSScriptRoot $pack.Dir
    $assetsRoot = Join-Path $packRoot 'assets/dragonminez_cultivation/textures'

    # Full mirror: drop the previous asset tree so removed textures disappear too.
    if (Test-Path $assetsRoot) {
        Remove-Item -Recurse -Force $assetsRoot
    }
    New-Item -ItemType Directory -Force -Path $assetsRoot | Out-Null

    $count = 0
    $sources = Get-ChildItem -Recurse -File -Filter '*.png' -Path $srcTextures | Sort-Object FullName

    foreach ($srcFile in $sources) {
        $relPath  = $srcFile.FullName.Substring($srcTextures.Length + 1)
        $destPath = Join-Path $assetsRoot $relPath
        $destDir  = Split-Path -Parent $destPath
        if (-not (Test-Path $destDir)) {
            New-Item -ItemType Directory -Force -Path $destDir | Out-Null
        }

        $src = [System.Drawing.Image]::FromFile($srcFile.FullName)
        try {
            $w = [int]$src.Width  * $pack.Scale
            $h = [int]$src.Height * $pack.Scale

            $bmp = New-Object System.Drawing.Bitmap($w, $h)
            try {
                $g = [System.Drawing.Graphics]::FromImage($bmp)
                $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
                $g.PixelOffsetMode    = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
                $g.DrawImage($src, 0, 0, $w, $h)
                $g.Dispose()

                # GDI+ premultiplies on the way through DrawImage, which zeroes the
                # RGB of fully-transparent (A=0) source pixels. Restore them so the
                # output is an exact pixel-for-pixel double of the source (invisible
                # either way, but keeps the packs byte-faithful to the 32x32 art).
                $srcBmp = New-Object System.Drawing.Bitmap($srcFile.FullName)
                try {
                    for ($sy = 0; $sy -lt $srcBmp.Height; $sy++) {
                        for ($sx = 0; $sx -lt $srcBmp.Width; $sx++) {
                            $c = $srcBmp.GetPixel($sx, $sy)
                            if ($c.A -ne 0) { continue }
                            $bx = $sx * $pack.Scale; $by = $sy * $pack.Scale
                            for ($oy = 0; $oy -lt $pack.Scale; $oy++) {
                                for ($ox = 0; $ox -lt $pack.Scale; $ox++) {
                                    $bmp.SetPixel($bx + $ox, $by + $oy, $c)
                                }
                            }
                        }
                    }
                }
                finally {
                    $srcBmp.Dispose()
                }

                $bmp.Save($destPath, [System.Drawing.Imaging.ImageFormat]::Png)
            }
            finally {
                $bmp.Dispose()
            }
            $count++
        }
        finally {
            $src.Dispose()
        }
    }

    # pack.mcmeta - pack_format 15 = Minecraft 1.20.1
    $mcmeta = @{ pack = @{ pack_format = 15; description = $pack.Desc } } | ConvertTo-Json -Depth 5
    [System.IO.File]::WriteAllText((Join-Path $packRoot 'pack.mcmeta'), $mcmeta + "`n", $utf8NoBom)

    Write-Host ("{0}: {1} texture(s) upscaled x{2} -> {3}" -f $pack.Dir, $count, $pack.Scale, $packRoot)
}

Write-Host 'Done. The build embeds these folders in the jar and the mod lists them in the Resource Packs menu - enable them there.'
