<#
.SYNOPSIS
    Composes the pill EFFECT icons from the shipped pill item art.

.DESCRIPTION
    Canon A59: the nine pill mob effects reuse the pill item's texture
    composition (layer0 base + layer1 overlay). Mechanics researched on
    1.20.1 (cited in the A59 report):

      - MobEffect has NO getIconLocation() in 1.20.1. The HUD and the
        inventory effect list resolve the icon as an atlas SPRITE keyed
        by the effect's registry id: assets/minecraft/atlases/
        mob_effects.json -> {"type":"directory","source":"mob_effect"}
        => assets/<ns>/textures/mob_effect/<effect-id>.png. A missing
        file renders the purple missing sprite, so each of the nine
        ids needs a file named exactly after it.
      - Gui.renderEffects blits the sprite with setColor(1,1,1,alpha)
        only - the ItemColor pipeline never touches the HUD icon, so
        the tint must be baked in here (pre-tinted, canon A57: the
        effect colour is the path ladder at the fixed realm/grade
        anchor).

    Recipe per path (3 unique composites, written once per effect id -
    the atlas keys sprites per EFFECT ID, so the nine files carry three
    distinct images):

        out = (item_base x A57_path_colour) alpha-composited with
              item_overlay (raw gleam - flagged simplification: the
              item tints layer1 with the stack's purity gleam, the
              icon bakes none)

    A57 colours = RealmTints.getRealmColor(path, R=1, G=9), i.e. the
    realm-1 entry of each path ladder at full A35 grade intensity.
    RealmTints (client.color.RealmTints) is the Java source of truth;
    the three values below are copied from its tables so this script
    stays dependency-free:

        physical 0xA08468, energy 0x3E6FA3, spiritual 0x5E4A8C

    RERUN AFTER PILL ART CHANGES:  powershell -ExecutionPolicy Bypass
    -File resourcepacks/generate_effect_icons.ps1
    then rerun resourcepacks/generate.ps1 so the HD packs pick the
    new icons up (generate.ps1 stays the source of truth for the
    pack contents).

.NOTES
    Same pipeline conventions as generate.ps1: System.Drawing,
    nearest-neighbour-free plain pixel math, rewrite outputs from
    scratch. 32x32 like every shipped source texture.
#>
[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$src = Join-Path $root 'src/main/resources/assets/dragonminez_cultivation/textures'
$srcItem = Join-Path $src 'item'
$dstDir = Join-Path $src 'mob_effect'
New-Item -ItemType Directory -Path $dstDir -Force | Out-Null

Add-Type -AssemblyName System.Drawing

# A57 fixed anchor: path ladder at realm 1, grade 9 (full intensity).
$paths = @{
    body    = @{ art = 'pill_body';    tint = (0xA0, 0x84, 0x68) }
    ki      = @{ art = 'pill_ki';      tint = (0x3E, 0x6F, 0xA3) }
    spirit  = @{ art = 'pill_spirit';  tint = (0x5E, 0x4A, 0x8C) }
}
# One icon per EFFECT id (atlas sprite key = registry path).
$types = @('meditation', 'nourishment', 'temporary_buff')

function Get-Composite([string]$basePath, [string]$overlayPath, [int[]]$tint) {
    $base = [System.Drawing.Bitmap]::FromFile($basePath)
    $overlay = [System.Drawing.Bitmap]::FromFile($overlayPath)
    try {
        if ($base.Width -ne 32 -or $base.Height -ne 32) {
            throw "expected 32x32 base art, got $($base.Width)x$($base.Height)"
        }
        $out = New-Object System.Drawing.Bitmap(32, 32)
        for ($x = 0; $x -lt 32; $x++) {
            for ($y = 0; $y -lt 32; $y++) {
                # layer0: the item pipeline's tint - multiplicative RGB.
                $b = $base.GetPixel($x, $y)
                $r = [int]($b.R * $tint[0] / 255)
                $g = [int]($b.G * $tint[1] / 255)
                $bl = [int]($b.B * $tint[2] / 255)
                $a = $b.A
                # layer1: the overlay's own gleam, alpha-composited on top.
                $o = $overlay.GetPixel($x, $y)
                if ($o.A -gt 0) {
                    $oa = $o.A / 255.0
                    $r = [int]($r * (1 - $oa) + $o.R * $oa)
                    $g = [int]($g * (1 - $oa) + $o.G * $oa)
                    $bl = [int]($bl * (1 - $oa) + $o.B * $oa)
                    $a = [Math]::Max($a, $o.A)
                }
                $out.SetPixel($x, $y,
                    [System.Drawing.Color]::FromArgb($a, $r, $g, $bl))
            }
        }
        return $out
    }
    finally {
        $base.Dispose()
        $overlay.Dispose()
    }
}

$written = 0
foreach ($pathName in $paths.Keys) {
    $spec = $paths[$pathName]
    $composite = Get-Composite `
        (Join-Path $srcItem "$($spec.art)_base.png") `
        (Join-Path $srcItem "$($spec.art)_overlay.png") `
        $spec.tint
    try {
        foreach ($type in $types) {
            $file = Join-Path $dstDir "pill_${type}_${pathName}.png"
            $composite.Save($file, [System.Drawing.Imaging.ImageFormat]::Png)
            $written++
            Write-Output "wrote textures/mob_effect/pill_${type}_${pathName}.png"
        }
    }
    finally {
        $composite.Dispose()
    }
}
Write-Output "done: $written effect icons (3 composites x $($types.Count) effect ids)"
