# PPT 보고서를 PowerPoint로 열어 PDF로 저장하고, 확인용 슬라이드 그림을 뽑음
# 실행: powershell -File 보고서/작업파일/export_ppt.ps1 [그림 폴더]
param([string]$PngDir = "")
$ErrorActionPreference = 'Stop'
$dir = Split-Path -Parent (Split-Path -Parent $PSCommandPath)
$pptx = (Get-ChildItem $dir -Filter 'CampusWizard_*_PPT.pptx' | Select-Object -First 1).FullName   # 파일명 한글을 스크립트에 쓰지 않음 (PowerShell 5.1 인코딩)
$pdf = [IO.Path]::ChangeExtension($pptx, '.pdf')
$app = New-Object -ComObject PowerPoint.Application
try {
    $p = $app.Presentations.Open($pptx, $true, $false, $false)
    $p.SaveAs($pdf, 32)
    "slides: " + $p.Slides.Count
    if ($PngDir) {
        New-Item -ItemType Directory -Force $PngDir | Out-Null
        Get-ChildItem $PngDir -Filter *.png | Remove-Item
        foreach ($s in $p.Slides) { $s.Export((Join-Path $PngDir ("s{0:D2}.png" -f $s.SlideIndex)), 'PNG', 1170, 827) }
    }
    $p.Close()
} finally {
    $app.Quit()
}
