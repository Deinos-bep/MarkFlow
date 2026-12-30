param([string]$Jdk = $env:JAVA_HOME)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath (Split-Path $PSScriptRoot)
& "$PSScriptRoot\Compilar.ps1" -Jdk $Jdk -Output 'build\staging'
New-Item -ItemType Directory -Force -Path release | Out-Null
$compiler = "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319\csc.exe"
$installer = 'MarkFlow-Setup-1.1.0.exe'
$resources = @(
    '/resource:build\staging\MarkFlow.exe,MarkFlow.exe'
    '/resource:build\staging\MarkFlow.jar,MarkFlow.jar'
    '/resource:build\staging\MarkFlow.ico,MarkFlow.ico'
    '/resource:LICENSE,LICENSE'
    '/resource:THIRD-PARTY-NOTICES.md,THIRD-PARTY-NOTICES.md'
    '/resource:windows\Uninstall.cmd,Uninstall.cmd'
)
& $compiler /nologo /target:winexe /codepage:65001 /reference:Microsoft.CSharp.dll /win32icon:build\staging\MarkFlow.ico "/out:release\$installer" $resources windows\Setup.cs
if ($LASTEXITCODE) { throw 'Error al generar el instalador.' }
$hash = (Get-FileHash -Algorithm SHA256 "release\$installer").Hash.ToLowerInvariant()
Set-Content -Encoding ascii -Path "release\$installer.sha256" -Value "$hash  $installer"
Write-Output "$hash  $installer"
