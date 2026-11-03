const fs = require('fs');
const { execSync } = require('child_process');

const psScript = `
Add-Type -AssemblyName System.Drawing

$srcPath = 'C:\\Users\\inama\\.gemini\\antigravity\\brain\\8fe9da2b-a16b-4ead-b491-1cef018ed12c\\.user_uploaded\\media_1793649614416_ab4c92b1.jpg'
$src = [System.Drawing.Image]::FromFile($srcPath)

function CropImage($img, $x, $y, $w, $h, $dest) {
    $rect = New-Object System.Drawing.Rectangle($x, $y, $w, $h)
    $bmp = New-Object System.Drawing.Bitmap($w, $h)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $destRect = New-Object System.Drawing.Rectangle(0, 0, $w, $h)
    $g.DrawImage($img, $destRect, $rect, [System.Drawing.GraphicsUnit]::Pixel)
    $g.Dispose()
    $bmp.Save($dest, [System.Drawing.Imaging.ImageFormat]::Jpeg)
    $bmp.Dispose()
    Write-Host "Created $dest"
}

# 1. Home Dashboard
CropImage $src 4 4 532 292 'resolvia\\screen_home.jpg'

# 2. DNS Server Library
CropImage $src 540 4 480 292 'resolvia\\screen_dns_library.jpg'

# 3. Setup Mode & Selection
CropImage $src 270 300 252 155 'resolvia\\screen_setup_mode.jpg'

# 4. Quick Setup
CropImage $src 526 300 252 155 'resolvia\\screen_quick_setup.jpg'

# 5. Applied Success
CropImage $src 782 300 238 155 'resolvia\\screen_applied_success.jpg'

# 6. Network Diagnostics & Speedometer
CropImage $src 4 460 262 112 'resolvia\\screen_speed_test.jpg'

# 7. Features & Protection
CropImage $src 270 460 252 112 'resolvia\\screen_features.jpg'

# 8. Settings & Preferences
CropImage $src 526 460 252 112 'resolvia\\screen_settings.jpg'

# 9. About Screen
CropImage $src 782 460 238 112 'resolvia\\screen_about.jpg'

$src.Dispose()
`;

fs.writeFileSync('crop.ps1', psScript);
console.log(execSync('powershell -ExecutionPolicy Bypass -File crop.ps1').toString());
fs.unlinkSync('crop.ps1');
