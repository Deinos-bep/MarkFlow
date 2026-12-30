$ErrorActionPreference = 'Stop'
$dist = Join-Path (Split-Path $PSScriptRoot) 'dist'
$exe = Join-Path $dist 'MarkFlow.exe'
if (!(Test-Path -LiteralPath $exe)) { throw 'Primero ejecuta Compilar.ps1.' }
$desktop = [Environment]::GetFolderPath('DesktopDirectory')
$link = Join-Path $desktop 'MarkFlow.lnk'
$shell = New-Object -ComObject WScript.Shell
$shortcut = $shell.CreateShortcut($link)
if ((Test-Path -LiteralPath $link) -and $shortcut.TargetPath -ne $exe) {
    throw 'Ya existe un acceso directo con ese nombre y otro destino.'
}
$shortcut.TargetPath = $exe
$shortcut.WorkingDirectory = $dist
$shortcut.IconLocation = (Join-Path $dist 'MarkFlow.ico') + ',0'
$shortcut.Description = 'MarkFlow | Convertir documentos a Markdown y texto'
$shortcut.Save()
Write-Output $link
