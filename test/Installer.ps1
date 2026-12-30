$ErrorActionPreference = 'Stop'
$root = Join-Path (Split-Path $PSScriptRoot) ('build\installer-' + [guid]::NewGuid().ToString('N'))
$desktop = (New-Item -ItemType Directory -Path "$root\Desktop" -Force).FullName
$programs = (New-Item -ItemType Directory -Path "$root\Programs" -Force).FullName
$install = [string](Join-Path $root 'MarkFlow')
$previous = (New-Item -ItemType Directory -Path "$root\previous" -Force).FullName
$package = (Resolve-Path "$PSScriptRoot\..\release\MarkFlow-Setup-1.1.0.exe").Path
$type = [Reflection.Assembly]::LoadFile($package).GetType('Setup')
$flags = [Reflection.BindingFlags]'Static,NonPublic'
$extract = $type.GetMethod('InstallFiles', $flags)
$shortcut = $type.GetMethod('InstallShortcut', $flags)
$shell = New-Object -ComObject WScript.Shell

function MakeLink($path, $target, $description) {
    $link = $shell.CreateShortcut($path)
    $link.TargetPath = $target
    $link.Description = $description
    $link.Save()
}

$extract.Invoke($null, @($previous))
$extract.Invoke($null, @($install))
$exe = Join-Path $install 'MarkFlow.exe'
MakeLink "$desktop\MarkFlow.lnk" "$previous\MarkFlow.exe" 'MarkFlow | Convertir documentos a Markdown y texto'
MakeLink "$desktop\MarkFlow 1.0.0.lnk" $exe 'MarkFlow | Markdown y texto'
MakeLink "$programs\MarkFlow.lnk" $exe 'MarkFlow | Markdown y texto'
MakeLink "$desktop\MarkFlow 2.0.lnk" "$env:WINDIR\notepad.exe" 'Otro programa'
Set-Content -LiteralPath "$install\documento.txt" -Value 'Prueba de conservacion'
$before = (Get-FileHash "$install\documento.txt").Hash
foreach ($iteration in 1,2) {
    $extract.Invoke($null, @($install))
    $shortcut.Invoke($null, @($install, $desktop, $programs))
    if ($shell.CreateShortcut("$desktop\MarkFlow.lnk").TargetPath -ne $exe) { throw 'Destino incorrecto' }
    if ((Test-Path "$desktop\MarkFlow 1.0.0.lnk") -or (Test-Path "$programs\MarkFlow.lnk")) { throw 'Duplicado' }
    if (!(Test-Path "$desktop\MarkFlow 2.0.lnk")) { throw 'Acceso ajeno eliminado' }
    if ((Get-FileHash "$install\documento.txt").Hash -ne $before) { throw 'Documento alterado' }
}
Write-Output 'Dos actualizaciones correctas. Se conserva un unico acceso de MarkFlow, el acceso ajeno y el documento.'
