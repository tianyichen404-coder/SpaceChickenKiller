param(
    [string]$SourcePath = "assets/art/normal/defense/defense_line_source.png",
    [string]$RuntimePath = "assets/art/normal/defense/defense_line.png"
)

$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.Drawing

$nativeWidth = 400; $nativeHeight = 40; $scale = 4
$transparent = [System.Drawing.Color]::FromArgb(0, 0, 0, 0)
$outline = [System.Drawing.Color]::FromArgb(255, 5, 16, 32)
$navy = [System.Drawing.Color]::FromArgb(255, 10, 35, 60)
$steel = [System.Drawing.Color]::FromArgb(255, 22, 73, 104)
$blue = [System.Drawing.Color]::FromArgb(255, 0, 123, 210)
$electric = [System.Drawing.Color]::FromArgb(255, 0, 196, 245)
$cyan = [System.Drawing.Color]::FromArgb(255, 70, 238, 255)
$white = [System.Drawing.Color]::FromArgb(255, 230, 255, 255)
$accent = [System.Drawing.Color]::FromArgb(255, 8, 92, 164)

$source = New-Object System.Drawing.Bitmap($nativeWidth, $nativeHeight, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
try {
    for ($y = 0; $y -lt $nativeHeight; $y++) { for ($x = 0; $x -lt $nativeWidth; $x++) { $source.SetPixel($x, $y, $transparent) } }
    # The top four rows are the visual energy beam; source y=0 maps to the runtime's top edge.
    for ($x = 0; $x -lt $nativeWidth; $x++) {
        $source.SetPixel($x, 0, $cyan); $source.SetPixel($x, 1, $white)
        $source.SetPixel($x, 2, $electric); $source.SetPixel($x, 3, $blue)
        $source.SetPixel($x, 4, $outline)
    }
    # Segmented mechanical rail directly under the beam.
    for ($x = 0; $x -lt $nativeWidth; $x++) {
        if (($x % 20) -lt 16) {
            $source.SetPixel($x, 5, $steel); $source.SetPixel($x, 6, $navy)
            if (($x % 20) -ge 3 -and ($x % 20) -le 12) { $source.SetPixel($x, 7, $accent) }
        }
    }
    # Five readable support pylons, with a larger central command pylon.
    foreach ($center in @(24, 106, 200, 294, 376)) {
        $half = if ($center -eq 200) { 15 } else { 11 }
        for ($y = 5; $y -lt 40; $y++) {
            $inset = if ($y -lt 10) { 0 } elseif ($y -lt 25) { 2 } else { 4 }
            for ($x = $center - $half + $inset; $x -le $center + $half - $inset; $x++) {
                if ($x -ge 0 -and $x -lt $nativeWidth) { $source.SetPixel($x, $y, $(if ($y -eq 5 -or $x -eq $center - $half + $inset -or $x -eq $center + $half - $inset) { $outline } else { $navy })) }
            }
        }
        for ($y = 9; $y -lt 18; $y++) { for ($x = $center - 4; $x -le $center + 4; $x++) { $source.SetPixel($x, $y, $(if ($x -eq $center - 4 -or $x -eq $center + 4) { $blue } elseif ($y -eq 12) { $white } else { $electric })) } }
        for ($y = 21; $y -lt 26; $y++) { for ($x = $center - 3; $x -le $center + 3; $x++) { $source.SetPixel($x, $y, $(if ($x -eq $center - 3 -or $x -eq $center + 3) { $blue } else { $steel })) } }
    }
    # Sparse hard-edged energy blocks make the rail read as energized without a blur.
    foreach ($x in @(49, 51, 144, 146, 254, 256, 349, 351)) { $source.SetPixel($x, 8, $electric); $source.SetPixel($x, 9, $cyan) }

    $sourceDirectory = Split-Path -Parent $SourcePath; $runtimeDirectory = Split-Path -Parent $RuntimePath
    [System.IO.Directory]::CreateDirectory($sourceDirectory) | Out-Null; [System.IO.Directory]::CreateDirectory($runtimeDirectory) | Out-Null
    $source.Save((Join-Path (Get-Location) $SourcePath), [System.Drawing.Imaging.ImageFormat]::Png)
    $runtime = [System.Drawing.Bitmap]::new([int]($nativeWidth * $scale), [int]($nativeHeight * $scale), [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    try {
        $graphics = [System.Drawing.Graphics]::FromImage($runtime)
        try {
            $graphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
            $graphics.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
            $graphics.CompositingMode = [System.Drawing.Drawing2D.CompositingMode]::SourceCopy
            $graphics.DrawImage($source, [System.Drawing.Rectangle]::new(0, 0, $runtime.Width, $runtime.Height), 0, 0, $source.Width, $source.Height, [System.Drawing.GraphicsUnit]::Pixel)
        } finally { $graphics.Dispose() }
        $runtime.Save((Join-Path (Get-Location) $RuntimePath), [System.Drawing.Imaging.ImageFormat]::Png)
    } finally { $runtime.Dispose() }
} finally { $source.Dispose() }
Write-Output "DEFENSE_LINE_CREATED source=${nativeWidth}x${nativeHeight} runtime=$($nativeWidth * $scale)x$($nativeHeight * $scale) scale=$scale"
