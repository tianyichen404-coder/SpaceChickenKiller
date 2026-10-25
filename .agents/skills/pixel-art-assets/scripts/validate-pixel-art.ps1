param(
    [Parameter(Mandatory = $true)][string]$SourcePath,
    [Parameter(Mandatory = $true)][string]$RuntimePath,
    [Parameter(Mandatory = $true)][int]$Scale,
    [Parameter(Mandatory = $true)][int]$BeamOffsetFromBottom
)

Add-Type -AssemblyName System.Drawing
function Open-Bitmap([string]$Path) { return [System.Drawing.Bitmap]::FromFile((Resolve-Path $Path)) }
function Key([System.Drawing.Color]$Color) { return "$($Color.A),$($Color.R),$($Color.G),$($Color.B)" }

$source = Open-Bitmap $SourcePath
$runtime = Open-Bitmap $RuntimePath
try {
    if ($runtime.Width -ne $source.Width * $Scale -or $runtime.Height -ne $source.Height * $Scale) {
        throw "Runtime dimensions are not an integer $Scale`x upscale of the source."
    }
    $palette = [System.Collections.Generic.HashSet[string]]::new()
    $transparent = 0
    for ($y = 0; $y -lt $source.Height; $y++) {
        for ($x = 0; $x -lt $source.Width; $x++) {
            $color = $source.GetPixel($x, $y)
            if ($color.A -ne 0 -and $color.A -ne 255) { throw "Source has a semi-transparent pixel at $x,$y." }
            if ($color.A -eq 0) { $transparent++ }
            [void]$palette.Add((Key $color))
            for ($dy = 0; $dy -lt $Scale; $dy++) {
                for ($dx = 0; $dx -lt $Scale; $dx++) {
                    if ((Key $runtime.GetPixel($x * $Scale + $dx, $y * $Scale + $dy)) -ne (Key $color)) {
                        throw "Runtime is not a nearest-neighbor upscale at source pixel $x,$y."
                    }
                }
            }
        }
    }
    if ($transparent -eq 0) { throw "Source background is not transparent." }
    if ($palette.Count -gt 16) { throw "Palette exceeds the 16-color pixel-art limit: $($palette.Count)." }
    if ($BeamOffsetFromBottom -lt 0 -or $BeamOffsetFromBottom -gt $runtime.Height) {
        throw "Beam offset is outside the runtime asset."
    }
    Write-Output "PIXEL_ART_VALIDATION_OK"
    Write-Output "source=$($source.Width)x$($source.Height) runtime=$($runtime.Width)x$($runtime.Height) scale=$Scale"
    Write-Output "palette=$($palette.Count) transparentPixels=$transparent beamOffsetFromBottom=$BeamOffsetFromBottom"
} finally {
    $source.Dispose(); $runtime.Dispose()
}
