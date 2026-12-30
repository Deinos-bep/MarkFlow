param([string]$Jdk = $env:JAVA_HOME, [string]$Output = 'dist')
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath (Split-Path $PSScriptRoot)
if (!$Jdk) { $Jdk = 'C:\Program Files\Java\latest\jdk-21' }
if (!(Test-Path "$Jdk\bin\javac.exe")) { throw 'Indica la ruta del JDK 21 con el parametro -Jdk.' }
$compiler = "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319\csc.exe"
New-Item -ItemType Directory -Force -Path build\classes,$Output | Out-Null
$sources = (Get-ChildItem src -Recurse -Filter '*.java').FullName
& "$Jdk\bin\javac.exe" --release 21 -encoding UTF-8 -d build\classes $sources
if ($LASTEXITCODE) { throw 'Error al compilar Java.' }
& "$Jdk\bin\jar.exe" --create --file "$Output\MarkFlow.jar" --main-class markflow.Main -C build\classes .
if ($LASTEXITCODE) { throw 'Error al generar el JAR.' }
& "$Jdk\bin\java.exe" -cp build\classes windows\MakeIcon.java "$Output\MarkFlow.ico"
if ($LASTEXITCODE) { throw 'Error al generar el icono.' }
& $compiler /nologo /target:winexe /codepage:65001 "/win32icon:$Output\MarkFlow.ico" "/out:$Output\MarkFlow.exe" windows\Launcher.cs
if ($LASTEXITCODE) { throw 'Error al generar el ejecutable.' }
