<p align="center">
  <img src="docs/images/markflow.png" width="96" alt="MarkFlow">
</p>

<h1 align="center">MarkFlow</h1>

<p align="center">
  Convert documents to Markdown and plain text on Windows.<br>
  <a href="README.md">Español</a> ·
  <a href="https://github.com/Johab-Fuel/MarkFlow/releases/download/v1.0.0/MarkFlow-Setup-1.0.0.exe">Download for Windows</a> ·
  <a href="https://github.com/Johab-Fuel/MarkFlow/releases/tag/v1.0.0">Version 1.0.0</a> ·
  <a href="LICENSE">MIT</a>
</p>

MarkFlow uses [Microsoft MarkItDown](https://github.com/microsoft/markitdown) to extract text from local documents. Convert a batch, review the results and copy chunks for ChatGPT, Claude, Gemini or Codex. The desktop interface is in Spanish.

| Light theme | Dark theme |
| --- | --- |
| ![Three sample documents queued in light mode](docs/images/light.png) | ![The same queue in dark mode](docs/images/dark.png) |

## Installation

**Requirements** · 64-bit Windows 11, .NET Framework 4.8 or newer, Java 21 or newer and a local MarkItDown installation. For a fresh MarkItDown setup, use Python 3.13 with the Windows `py` launcher. MarkFlow normally installs without administrator privileges.

1. Install a [JDK 21](https://adoptium.net/temurin/releases/?version=21) for Windows x64. Set `JAVA_HOME` or add its `bin` directory to `PATH`.
2. Keep your existing MarkItDown installation if you have one. Otherwise, run the PowerShell commands below to create a new environment.
3. Download [MarkFlow-Setup-1.0.0.exe](https://github.com/Johab-Fuel/MarkFlow/releases/download/v1.0.0/MarkFlow-Setup-1.0.0.exe) and check its [SHA-256](https://github.com/Johab-Fuel/MarkFlow/releases/download/v1.0.0/MarkFlow-Setup-1.0.0.exe.sha256).
4. Run the installer, then open **MarkFlow** from Start or the desktop. In **Configuración** (Settings), click **Verificar** to check the detected version.

```powershell
$envDir = Join-Path $env:USERPROFILE 'MarkFlow\.venv'
py -3.13 -m venv $envDir
& "$envDir\Scripts\python.exe" -m pip install "markitdown[all]==0.1.9"
& "$envDir\Scripts\markitdown.exe" --version
```

Compare this command's output with the downloaded `.sha256` file.

```powershell
Get-FileHash -Algorithm SHA256 .\MarkFlow-Setup-1.0.0.exe
```

On first launch MarkFlow checks `MARKITDOWN_EXE`, the active virtual environment, `PATH` and common user locations, including `%USERPROFILE%\MarkFlow\.venv\Scripts`. For a custom installation, select `markitdown.exe` in **Configuración → Ruta del ejecutable** and save. Saved settings take precedence.

The installer places files in `%LOCALAPPDATA%\Programs\MarkFlow`. To uninstall, close MarkFlow and use **Windows Settings → Apps → Installed apps**. This keeps exported documents, history, preferences and MarkItDown.

## Conversion and editing

1. Drop files onto the drop area or use **Seleccionar archivos**. You can select multiple files at once.
2. Choose Markdown (`.md`) or plain text (`.txt`) and a destination. The default is `%USERPROFILE%\MarkFlow\Resultados`.
3. Select **Convertir**. Progress advances by file. **Cancelar** stops the active process and keeps finished outputs.
4. Open a result or browse **Historial**. Switch between **Editor**, **Vista Markdown** and **Original**. Use Ctrl+F to search, **Copiar todo** to copy all text and Ctrl+S to save a copy. Existing names receive a numeric suffix.

| Formats | Examples |
| --- | --- |
| Documents | Text-based PDF, DOCX, PPTX |
| Spreadsheets and data | XLSX, XLS, CSV, JSON, XML |
| Web and text | HTML, Markdown, TXT |
| Other | EPUB and formats supported by your MarkItDown installation |

Support varies by installed extras and file content. Scanned PDFs without a text layer may require OCR first. The Markdown preview supports headings, emphasis, simple lists, quotations, tables and code.

### AI workflows

Use **Optimizar para IA** to adjust spacing, blank lines and invisible characters and preserve headings, tables and code blocks. Enable **Dividir para copiar por fragmentos** and set a limit. In the editor, **Fragmentos** lets you copy individual chunks.

Statistics include source and result sizes, words, characters, estimated tokens and conversion time. The token estimate groups up to four letters or digits and counts individual punctuation marks. Size reduction compares bytes and can be negative if the output grows.

## Privacy

MarkFlow runs the local converter without cloud services, telemetry or accounts. A Python audit hook blocks network connections. Formats requiring remote services, such as Google speech transcription, may fail. The preview does not load remote images.

History and settings are stored under `%LOCALAPPDATA%\MarkFlow`. History includes file paths and a local copy of the original extracted text. **Borrar historial** removes these records and internal copies while retaining source and exported files. Text is copied to the clipboard only on request.

## Build and test

The project uses Java 21, Swing, Java2D, Ant, NetBeans and a C# launcher and installer built with .NET Framework. Open the root as a Java Ant project in NetBeans. **Build** generates `dist/MarkFlow.jar` and **Run** starts `markflow.Main`.

Set `JAVA_HOME` and run these PowerShell commands from the project root. The second creates a shortcut to the local build. The third generates the Windows installer and SHA-256 in `release/`.

```powershell
.\windows\Compilar.ps1
.\windows\Instalar.ps1
.\windows\Empaquetar.ps1
```

For tests, set `MARKITDOWN_EXE` to your executable's absolute path. Use Python from that environment to generate synthetic documents. The Ant `test` target requires an interactive desktop session.

```powershell
$env:MARKITDOWN_EXE = "$env:USERPROFILE\MarkFlow\.venv\Scripts\markitdown.exe"
& (Join-Path (Split-Path $env:MARKITDOWN_EXE) 'python.exe') test\fixtures.py
ant test
```

| MVC architecture | Responsibility |
| --- | --- |
| `model/` | Entities, status and options |
| `view/` | Swing windows, themes, editor and icons |
| `controller/` | Workflow, queue and background tasks |
| `service/` | Detection, ProcessBuilder, exports and text processing |
| `dao/` | Settings and local history |
| `Main.java`, `windows/` | Entry point, launcher and packaging |

## Author and license

Developed by **Edison Johab Fuel Casagallo**. Original code is distributed under the [MIT license](LICENSE). See the [third-party notices](THIRD-PARTY-NOTICES.md) and [release notes](docs/release-notes.md).

Credit to the Microsoft MarkItDown team. MarkFlow is an independent project and is not an official Microsoft application.
