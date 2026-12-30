<p align="center">
  <img src="docs/images/markflow.png" width="96" alt="MarkFlow">
</p>

<h1 align="center">MarkFlow</h1>

<p align="center">
  Convert documents and transcribe audio and video locally on Windows.<br>
  <a href="README.md">Español</a> ·
  <a href="https://github.com/Deinos-bep/MarkFlow/releases/download/v1.1.0/MarkFlow-Setup-1.1.0.exe">Download for Windows</a> ·
  <a href="https://github.com/Deinos-bep/MarkFlow/releases/tag/v1.1.0">Version 1.1.0</a> ·
  <a href="LICENSE">MIT</a>
</p>

MarkFlow uses [Microsoft MarkItDown](https://github.com/microsoft/markitdown) to extract text from local documents. Convert a batch, review the results and copy chunks for ChatGPT, Claude, Gemini or Codex. The desktop interface is in Spanish.

| Light theme | Dark theme |
| --- | --- |
| ![Three sample documents queued in light mode](docs/images/light.png) | ![The same queue in dark mode](docs/images/dark.png) |

| Audio and video · Light | Audio and video · Dark |
| --- | --- |
| ![Audio and video queue in light mode](docs/images/media-light.png) | ![Audio and video queue in dark mode](docs/images/media-dark.png) |

## Installation

**Requirements** · 64-bit Windows 11, .NET Framework 4.8 or newer, Java 21 or newer and the tools for each module. Documents use MarkItDown. Audio and video use Whisper.cpp and FFmpeg. For a fresh MarkItDown setup, use Python 3.13 with the Windows `py` launcher. MarkFlow normally installs without administrator privileges.

1. Install a [JDK 21](https://adoptium.net/temurin/releases/?version=21) for Windows x64. Set `JAVA_HOME` or add its `bin` directory to `PATH`.
2. Keep your existing MarkItDown installation if you have one. Otherwise, run the PowerShell commands below to create a new environment.
3. Download [MarkFlow-Setup-1.1.0.exe](https://github.com/Deinos-bep/MarkFlow/releases/download/v1.1.0/MarkFlow-Setup-1.1.0.exe) and check its [SHA-256](https://github.com/Deinos-bep/MarkFlow/releases/download/v1.1.0/MarkFlow-Setup-1.1.0.exe.sha256).
4. Run the installer, then open **MarkFlow** from the desktop. In **Configuración** (Settings), click **Verificar** to check the detected version.

```powershell
$envDir = Join-Path $env:USERPROFILE 'MarkFlow\.venv'
py -3.13 -m venv $envDir
& "$envDir\Scripts\python.exe" -m pip install "markitdown[all]==0.1.9"
& "$envDir\Scripts\markitdown.exe" --version
```

Compare this command's output with the downloaded `.sha256` file.

```powershell
Get-FileHash -Algorithm SHA256 .\MarkFlow-Setup-1.1.0.exe
```

On first launch MarkFlow checks `MARKITDOWN_EXE`, the active virtual environment, `PATH` and common user locations, including `%USERPROFILE%\MarkFlow\.venv\Scripts`. For a custom installation, select `markitdown.exe` in **Configuración → Ruta del ejecutable** and save. Saved settings take precedence.

Updates replace the app in place and reuse the single `MarkFlow` desktop shortcut. The installer places files in `%LOCALAPPDATA%\Programs\MarkFlow`. To uninstall, close MarkFlow and use **Windows Settings → Apps → Installed apps**. This keeps exported documents, history, preferences and MarkItDown.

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

## Audio and video

Choose **Audio y video** in the sidebar. Its queue and transcription controls are separate from **Documentos**. The output folder, history and settings are shared.

1. Install [Whisper.cpp](https://github.com/ggml-org/whisper.cpp) and [FFmpeg](https://ffmpeg.org/download.html#build-windows) if needed. Keep the Whisper DLLs next to `whisper-cli.exe`. Transcription requires `ffmpeg.exe` and `ffprobe.exe` in the same directory. `ffplay.exe` enables local playback.
2. Place a [compatible model](https://huggingface.co/ggerganov/whisper.cpp) in the models directory. For example, `ggml-small.bin` supports English and Spanish. MarkFlow never downloads models.
3. Under **Configuración**, click **Detectar** or select the Whisper executable, model directory and FFmpeg. Save the settings. MarkFlow checks `%USERPROFILE%\Documents\whisper.cpp`, the `WHISPER_EXE`, `WHISPER_MODELS` and `FFMPEG_EXE` variables and executables on `PATH`.
4. Add one or more recordings. Choose a model, language or **Automático**, and output format. Optionally enter technical terms to guide recognition. This context stays in memory for the session.
5. Select **Transcribir**. FFmpeg extracts the first audio track as 16 kHz mono WAV. The screen shows duration, elapsed time and progress reported by the tools. **Cancelar** stops the active process.

The model list shows detected GGML files, size and profile. Tiny prioritizes speed, Base is lightweight, Small balances speed and accuracy, Medium uses more resources, and Large is the most demanding. Models ending in `.en` support English only. GPU availability depends on the build and drivers. The tested installation used CPU.

Use **Optimizar para IA** to clean whitespace, include timestamps and set an estimated token limit for chunks. In the editor, compare original and current token estimates, search, copy, and play from a segment. **Guardar como** exports TXT, Markdown, SRT and VTT. Keep one line per segment when editing subtitles to preserve synchronization. The transcript does not identify speakers.

MP3, WAV, M4A, MP4 and MOV were tested. Compatibility depends on the tracks and FFmpeg decoders. History filters include **Todos** (all), **Documentos**, **Audio** and **Video**.

## Privacy

MarkFlow runs the local converter without cloud services, telemetry or accounts. A Python audit hook blocks network connections. Formats requiring remote services, such as Google speech transcription, may fail. The preview does not load remote images. FFmpeg is restricted to local file input. Temporary WAV files are removed after processing. The history stores the original transcript and timestamps.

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

To include the media integration test, set `MARKFLOW_SAMPLE` to an absolute path to a short local WAV with English speech, such as the `samples/jfk.wav` file from Whisper.cpp. Run `ant test` again. The test generates an MP4 from the sample and checks the actual local tools, including FFplay. No recordings are bundled.

## Author and license

Developed by **Edison Johab Fuel Casagallo**. Original code is distributed under the [MIT license](LICENSE). See the [third-party notices](THIRD-PARTY-NOTICES.md) and [release notes](docs/release-notes.md).

Credit to the Microsoft MarkItDown team. MarkFlow is an independent project and is not an official Microsoft application.
