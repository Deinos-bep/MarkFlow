$ErrorActionPreference = 'Stop'
$dist = Join-Path (Split-Path $PSScriptRoot) 'dist'
$link = Join-Path ([Environment]::GetFolderPath('DesktopDirectory')) 'MarkFlow.lnk'
if (Test-Path -LiteralPath $link) {
    $shell = New-Object -ComObject WScript.Shell
    if ($shell.CreateShortcut($link).TargetPath -eq (Join-Path $dist 'MarkFlow.exe')) {
        Remove-Item -LiteralPath $link
    }
}
foreach ($file in 'MarkFlow.exe','MarkFlow.jar','MarkFlow.ico') {
    $path = Join-Path $dist $file
    if (Test-Path -LiteralPath $path) { Remove-Item -LiteralPath $path }
}
Write-Output 'MarkFlow desinstalado. Se conservan los documentos, las preferencias y el historial.'
