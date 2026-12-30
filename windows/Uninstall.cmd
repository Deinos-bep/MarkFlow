@echo off
setlocal
set "MARKFLOW_DIR=%~dp0"
cd /d "%TEMP%"
powershell.exe -NoProfile -NonInteractive -Command "$ErrorActionPreference='Stop'; $p=$env:MARKFLOW_DIR; $exe=Join-Path $p 'MarkFlow.exe'; $shell=New-Object -ComObject WScript.Shell; foreach($folder in 'DesktopDirectory','Programs'){foreach($name in 'MarkFlow.lnk','MarkFlow 1.0.0.lnk','MarkFlow 1.1.0.lnk'){$link=Join-Path ([Environment]::GetFolderPath($folder)) $name; if((Test-Path -LiteralPath $link) -and ($shell.CreateShortcut($link).TargetPath -eq $exe)){Remove-Item -LiteralPath $link}}}; foreach($name in 'MarkFlow.jar','MarkFlow.exe','MarkFlow.ico','LICENSE','THIRD-PARTY-NOTICES.md'){$file=Join-Path $p $name; if(Test-Path -LiteralPath $file){Remove-Item -LiteralPath $file}}; $key='HKCU:\Software\Microsoft\Windows\CurrentVersion\Uninstall\MarkFlow'; if((Test-Path -LiteralPath $key) -and ((Get-ItemProperty -LiteralPath $key).InstallLocation -eq $p.TrimEnd('\'))){Remove-Item -LiteralPath $key}"
if errorlevel 1 exit /b 1
rem Defer self-removal until cmd.exe has finished reading the batch file.
start "" /b powershell.exe -NoProfile -NonInteractive -Command "Start-Sleep -Milliseconds 500; $dir=$env:MARKFLOW_DIR; Remove-Item -LiteralPath (Join-Path $dir 'Uninstall.cmd') -ErrorAction Stop; if([IO.Directory]::GetFileSystemEntries($dir).Length -eq 0){[IO.Directory]::Delete($dir)}"
exit /b %errorlevel%
