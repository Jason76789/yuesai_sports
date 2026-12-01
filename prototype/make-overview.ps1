param([string]$Version = 'images-v2')
Add-Type -AssemblyName System.Drawing
$folder = Join-Path $PSScriptRoot $Version
$files = Get-ChildItem $folder -Filter '*.png' | Where-Object { $_.Name -ne '00-总览.png' } | Sort-Object Name
$canvas = New-Object System.Drawing.Bitmap(1200, 1620)
$graphics = [System.Drawing.Graphics]::FromImage($canvas)
$graphics.Clear([System.Drawing.Color]::White)
$font = New-Object System.Drawing.Font('Arial', 12)
for ($i = 0; $i -lt $files.Count; $i++) {
  $x = ($i % 3) * 400
  $y = [math]::Floor($i / 3) * 270
  $graphics.DrawString($files[$i].BaseName.Substring(0,2), $font, [System.Drawing.Brushes]::Black, $x, $y)
  $img = [System.Drawing.Image]::FromFile($files[$i].FullName)
  $graphics.DrawImage($img, $x, ($y+25), 380, 230)
  $img.Dispose()
}
$canvas.Save((Join-Path $folder '00-总览.png'))
$graphics.Dispose()
$canvas.Dispose()
