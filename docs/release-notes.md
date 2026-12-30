## MarkFlow 1.1.0

**Documentos** conserva la conversión con Microsoft MarkItDown y su acento violeta. **Audio y video** incorpora una cola independiente con acento coral y transcripción local mediante Whisper.cpp y FFmpeg. Cambia de pantalla desde la barra lateral de la misma ventana. El historial compartido conserva los registros anteriores y permite filtrar por tipo.

- Transcribe varios archivos con selección de modelo, idioma, contexto opcional y progreso por etapa.
- Edita, busca, copia el texto completo o por fragmentos y compara los tokens estimados antes y después.
- Reproduce desde una marca de tiempo con FFplay y exporta TXT, Markdown, SRT o VTT.

**Instalación** · Cierra MarkFlow y ejecuta `MarkFlow-Setup-1.1.0.exe` en Windows 11 con Java 21 o posterior. Comprueba el SHA-256 con el archivo adjunto. El instalador actualiza la aplicación en la misma carpeta y mantiene un único acceso directo llamado MarkFlow en el escritorio. Conserva las preferencias y el historial. Los conversores y modelos se instalan aparte. Consulta la [guía en español](https://github.com/Deinos-bep/MarkFlow/blob/main/README.md#audio-y-video).

**Pruebas** · En un equipo Windows 11 se probaron seis formatos de documento con MarkItDown 0.1.9 y grabaciones WAV, MP3, M4A, MP4 y MOV con Whisper.cpp 1.9.5-dev, Small en CPU y FFmpeg 9.0.2. Se verificaron ambos temas, los filtros, la cancelación y las exportaciones. La aceleración GPU y otros equipos quedan sin comprobar.

---

**Documents** retains Microsoft MarkItDown conversion and its violet accent. **Audio y video** adds an independent coral-accented queue for local transcription using Whisper.cpp and FFmpeg. Switch modules from the sidebar in the same window. Shared history retains previous records and supports type filters.

- Transcribe batches with model selection, language, optional context and stage progress.
- Edit, search, copy full text or chunks and compare estimated tokens before and after cleanup.
- Play from a timestamp with FFplay and export TXT, Markdown, SRT or VTT.

**Installation** · Close MarkFlow and run `MarkFlow-Setup-1.1.0.exe` on Windows 11 with Java 21 or later. Verify the SHA-256 against the attached checksum. The installer updates the app in place and keeps one desktop shortcut named MarkFlow. Settings and history are preserved. Install the conversion tools and models separately. See the [English guide](https://github.com/Deinos-bep/MarkFlow/blob/main/README.en.md#audio-and-video).

**Testing** · One Windows 11 computer was used to test six document formats with MarkItDown 0.1.9 and WAV, MP3, M4A, MP4 and MOV with Whisper.cpp 1.9.5-dev, Small on CPU and FFmpeg 9.0.2. Both themes, filters, cancellation and exports were checked. GPU acceleration and other computers have not been tested.

Developed by Edison Johab Fuel Casagallo. Independent MIT-licensed project.
