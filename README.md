<p align="center">
  <img src="docs/images/markflow.png" width="96" alt="MarkFlow">
</p>

<h1 align="center">MarkFlow</h1>

<p align="center">
  Convierte documentos y transcribe audio y video en Windows, de forma local.<br>
  <a href="README.en.md">English</a> ·
  <a href="https://github.com/Deinos-bep/MarkFlow/releases/download/v1.1.0/MarkFlow-Setup-1.1.0.exe">Descargar para Windows</a> ·
  <a href="https://github.com/Deinos-bep/MarkFlow/releases/tag/v1.1.0">Versión 1.1.0</a> ·
  <a href="LICENSE">MIT</a>
</p>

MarkFlow usa [Microsoft MarkItDown](https://github.com/microsoft/markitdown) para extraer el texto de documentos locales. Convierte varios archivos en una sola operación, revisa el contenido y copia fragmentos para ChatGPT, Claude, Gemini o Codex. La interfaz está en español.

| Modo claro | Modo oscuro |
| --- | --- |
| ![Cola de tres documentos de prueba en modo claro](docs/images/light.png) | ![La misma cola en modo oscuro](docs/images/dark.png) |

| Audio y video · Claro | Audio y video · Oscuro |
| --- | --- |
| ![Cola de audio y video en modo claro](docs/images/media-light.png) | ![Cola de audio y video en modo oscuro](docs/images/media-dark.png) |

## Instalación

**Requisitos** · Windows 11 de 64 bits, .NET Framework 4.8 o posterior, Java 21 o posterior y las herramientas del módulo que uses. Documentos requiere MarkItDown. Audio y video requiere Whisper.cpp y FFmpeg. Para instalar MarkItDown desde cero, usa Python 3.13 y el lanzador `py`. MarkFlow no requiere permisos de administrador para su instalación habitual.

1. Instala un [JDK 21](https://adoptium.net/temurin/releases/?version=21) para Windows x64. Configura `JAVA_HOME` o añade su carpeta `bin` a `PATH`.
2. Si ya tienes MarkItDown, conserva esa instalación. Para instalarlo en un entorno nuevo, ejecuta en PowerShell los comandos siguientes.
3. Descarga [MarkFlow-Setup-1.1.0.exe](https://github.com/Deinos-bep/MarkFlow/releases/download/v1.1.0/MarkFlow-Setup-1.1.0.exe) y comprueba su [SHA-256](https://github.com/Deinos-bep/MarkFlow/releases/download/v1.1.0/MarkFlow-Setup-1.1.0.exe.sha256).
4. Ejecuta el instalador y abre **MarkFlow** desde el escritorio. En **Configuración**, pulsa **Verificar** para ver la versión detectada.

```powershell
$envDir = Join-Path $env:USERPROFILE 'MarkFlow\.venv'
py -3.13 -m venv $envDir
& "$envDir\Scripts\python.exe" -m pip install "markitdown[all]==0.1.9"
& "$envDir\Scripts\markitdown.exe" --version
```

Para verificar el instalador, compara el resultado de este comando con el valor del archivo `.sha256` descargado.

```powershell
Get-FileHash -Algorithm SHA256 .\MarkFlow-Setup-1.1.0.exe
```

En el primer inicio, MarkFlow busca el ejecutable en `MARKITDOWN_EXE`, el entorno virtual activo, `PATH` y varias ubicaciones de usuario, incluida `%USERPROFILE%\MarkFlow\.venv\Scripts`. Si usas otro entorno, selecciona su archivo `markitdown.exe` en **Configuración → Ruta del ejecutable** y guarda los cambios. Las preferencias guardadas tienen prioridad.

Las actualizaciones reemplazan la versión anterior y reutilizan el único acceso directo `MarkFlow` del escritorio. El instalador coloca los archivos en `%LOCALAPPDATA%\Programs\MarkFlow`. Para desinstalar, cierra MarkFlow y usa **Configuración de Windows → Aplicaciones → Aplicaciones instaladas**. Se conservan los resultados, el historial, las preferencias y la instalación de MarkItDown.

## Conversión y edición

1. Arrastra archivos al recuadro o usa **Seleccionar archivos**. Puedes seleccionar varios a la vez.
2. Elige Markdown (`.md`) o texto plano (`.txt`) y la carpeta de salida. El destino predeterminado es `%USERPROFILE%\MarkFlow\Resultados`.
3. Pulsa **Convertir**. El progreso avanza por archivo. **Cancelar** detiene el proceso activo y conserva los resultados terminados.
4. Abre un resultado o consulta el **Historial**. Alterna entre **Editor**, **Vista Markdown** y **Original**. Usa Ctrl+F para buscar, **Copiar todo** para copiar el contenido y Ctrl+S para guardar una copia. Si un nombre ya existe, MarkFlow añade un sufijo numérico.

| Formatos | Ejemplos |
| --- | --- |
| Documentos | PDF con texto, DOCX, PPTX |
| Hojas y datos | XLSX, XLS, CSV, JSON, XML |
| Web y texto | HTML, Markdown, TXT |
| Otros | EPUB y formatos disponibles en la instalación de MarkItDown |

La compatibilidad depende de los extras instalados y del contenido. Un PDF escaneado sin capa de texto puede necesitar OCR previo. La vista Markdown muestra títulos, énfasis, listas sencillas, citas, tablas y código.

### Optimización para IA

**Optimizar para IA** permite ajustar espacios, líneas vacías y caracteres invisibles, además de conservar títulos, tablas y bloques de código. Activa **Dividir para copiar por fragmentos** y define un límite. En el editor, **Fragmentos** permite copiar cada sección por separado.

Las estadísticas incluyen tamaño original y resultante, palabras, caracteres, tokens estimados y tiempo de conversión. La estimación agrupa hasta cuatro letras o dígitos y cuenta signos individuales. El porcentaje de reducción compara tamaños en bytes y puede ser negativo si la salida crece.

## Audio y video

Selecciona **Audio y video** en la barra lateral. La cola y los ajustes de transcripción se mantienen separados de **Documentos**. La carpeta de salida, el historial y la configuración son comunes.

1. Instala [Whisper.cpp](https://github.com/ggml-org/whisper.cpp) y [FFmpeg](https://ffmpeg.org/download.html#build-windows) si aún no los tienes. Conserva las DLL de Whisper junto a `whisper-cli.exe`. Para la transcripción hacen falta `ffmpeg.exe` y `ffprobe.exe` en la misma carpeta. `ffplay.exe` permite escuchar la grabación.
2. Coloca un [modelo compatible](https://huggingface.co/ggerganov/whisper.cpp) en el directorio de modelos. Por ejemplo, `ggml-small.bin` admite español e inglés. MarkFlow nunca descarga modelos.
3. En **Configuración**, pulsa **Detectar** o selecciona el ejecutable de Whisper, la carpeta de modelos y FFmpeg. Guarda los cambios. MarkFlow reconoce la instalación de Whisper en `%USERPROFILE%\Documents\whisper.cpp`, las variables `WHISPER_EXE`, `WHISPER_MODELS`, `FFMPEG_EXE` y los ejecutables en `PATH`.
4. Añade uno o varios archivos. Elige el modelo, el idioma o **Automático**, el formato y, si quieres, escribe términos técnicos para orientar el reconocimiento. El contexto se mantiene solo durante la sesión.
5. Pulsa **Transcribir**. FFmpeg extrae la primera pista de audio a WAV mono de 16 kHz. La interfaz muestra la duración, el tiempo transcurrido y el progreso que comunica cada herramienta. **Cancelar** detiene el proceso en curso.

La lista muestra los modelos GGML detectados, su tamaño y su perfil. Tiny prioriza la velocidad, Base es ligero, Small equilibra velocidad y precisión, Medium usa más recursos y Large tiene la mayor demanda. Los modelos `.en` solo admiten inglés. La opción GPU depende de la compilación y los controladores disponibles. En la instalación probada se utilizó CPU.

**Optimizar para IA** permite limpiar espacios y saltos, incluir marcas de tiempo y elegir el límite de tokens estimados por fragmento. En el editor puedes comparar los tokens del texto original y el actual, buscar, copiar y escuchar desde un segmento. **Guardar como** admite TXT, Markdown, SRT y VTT. Conserva una línea por segmento para mantener la sincronización al editar subtítulos. La transcripción no identifica hablantes.

Se probaron MP3, WAV, M4A, MP4 y MOV. La compatibilidad depende de las pistas y de los decodificadores de FFmpeg. El historial permite filtrar por **Todos**, **Documentos**, **Audio** y **Video**.

## Privacidad

MarkFlow invoca el conversor local sin servicios en la nube, telemetría ni cuentas. El proceso de Python bloquea las conexiones de red mediante un mecanismo de auditoría. Los formatos que requieren servicios externos, como la transcripción de voz mediante Google, pueden fallar. La aplicación no carga imágenes remotas en la vista previa. FFmpeg se limita a archivos locales. Los WAV temporales se eliminan al terminar. El historial conserva la transcripción original y sus marcas de tiempo.

El historial y las preferencias se guardan en `%LOCALAPPDATA%\MarkFlow`. El historial incluye rutas de los archivos y una copia local del texto extraído antes de optimizarlo. **Borrar historial** elimina esos registros y copias internas. Conserva los documentos originales y los archivos exportados. El contenido solo se copia al portapapeles cuando lo solicitas.

## Compilar y probar

El proyecto usa Java 21, Swing, Java2D, Ant, NetBeans y un lanzador e instalador en C# compilados con .NET Framework. Abre la raíz como proyecto Java con Ant en NetBeans. **Construir** genera `dist/MarkFlow.jar` y **Ejecutar** inicia `markflow.Main`.

Para compilar desde PowerShell, configura `JAVA_HOME` y ejecuta los comandos desde la raíz. El segundo comando crea el acceso directo de la compilación local. El tercero genera el instalador y su SHA-256 en `release/`.

```powershell
.\windows\Compilar.ps1
.\windows\Instalar.ps1
.\windows\Empaquetar.ps1
```

Para probar, configura `MARKITDOWN_EXE` con la ruta absoluta de tu ejecutable. Utiliza el Python del mismo entorno para crear documentos sintéticos. El objetivo `test` de Ant necesita una sesión de escritorio.

```powershell
$env:MARKITDOWN_EXE = "$env:USERPROFILE\MarkFlow\.venv\Scripts\markitdown.exe"
& (Join-Path (Split-Path $env:MARKITDOWN_EXE) 'python.exe') test\fixtures.py
ant test
```

| Arquitectura MVC | Responsabilidad |
| --- | --- |
| `model/` | Entidades, estados y opciones |
| `view/` | Ventanas Swing, temas, editor e iconos |
| `controller/` | Flujo de trabajo, cola y tareas en segundo plano |
| `service/` | Detección, ProcessBuilder, exportación y procesamiento de texto |
| `dao/` | Preferencias e historial local |
| `Main.java`, `windows/` | Entrada de la aplicación, lanzador y empaquetado |

Para incluir la prueba multimedia, establece `MARKFLOW_SAMPLE` con la ruta absoluta de un WAV breve en inglés, por ejemplo `samples/jfk.wav` de Whisper.cpp. Ejecuta de nuevo `ant test`. La prueba crea un MP4 a partir de la muestra y comprueba las herramientas locales, incluido FFplay. El proyecto no incluye grabaciones.

## Autor y licencia

Desarrollado por **Edison Johab Fuel Casagallo**. Código propio bajo [licencia MIT](LICENSE). Consulta los [avisos de terceros](THIRD-PARTY-NOTICES.md) y las [notas de la versión](docs/release-notes.md).

Gracias al equipo de Microsoft MarkItDown. MarkFlow es un proyecto independiente y no es una aplicación oficial de Microsoft.
