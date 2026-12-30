# Avisos de terceros / Third-party notices

La licencia MIT de MarkFlow cubre el código y los recursos propios. Las herramientas externas y sus dependencias se instalan por separado y conservan sus licencias originales.

MarkFlow's MIT license covers its own code and assets. External tools and their dependencies are installed separately and retain their original licenses.

| Componente / Component | Uso / Purpose | Licencia / License |
| --- | --- | --- |
| [Microsoft MarkItDown](https://github.com/microsoft/markitdown) | CLI de conversión / Conversion CLI | [MIT, Copyright (c) Microsoft Corporation](https://github.com/microsoft/markitdown/blob/main/LICENSE) |
| [Whisper.cpp](https://github.com/ggml-org/whisper.cpp) | Transcripción local / Local transcription | [MIT, Copyright (c) 2023–2026 The ggml authors](https://github.com/ggml-org/whisper.cpp/blob/master/LICENSE) |
| [Whisper](https://github.com/openai/whisper) | Modelos originales / Original models | [MIT](https://github.com/openai/whisper/blob/main/LICENSE) |
| [FFmpeg, FFprobe, FFplay](https://ffmpeg.org/) | Extracción y reproducción / Extraction and playback | [LGPL or GPL, depending on build](https://ffmpeg.org/legal.html) |
| [Python](https://www.python.org/) | Entorno de MarkItDown / MarkItDown runtime | [PSF and other notices](https://docs.python.org/3/license.html) |
| [Oracle JDK 21](https://www.oracle.com/java/technologies/downloads/) | Java, Swing, AWT | [Oracle NFTC](https://www.oracle.com/downloads/licenses/no-fee-license.html) |
| [OpenJDK](https://openjdk.org/) | Alternativa de Java / Java alternative | [GPLv2 with Classpath Exception](https://openjdk.org/legal/gplv2+ce.html) |
| [.NET Framework](https://dotnet.microsoft.com/en-us/download/dotnet-framework) | Lanzador e instalador / Launcher and installer | [Microsoft terms](https://www.microsoft.com/en-us/useterms) |
| [Apache Ant](https://ant.apache.org/) | Compilación y pruebas / Build and tests | [Apache 2.0](https://www.apache.org/licenses/LICENSE-2.0) |
| [Apache NetBeans](https://netbeans.apache.org/) | IDE opcional / Optional IDE | [Apache 2.0](https://github.com/apache/netbeans/blob/master/LICENSE) |

El instalador incluye solo los binarios de MarkFlow, su icono y los avisos. No redistribuye el JDK, .NET Framework, Python, MarkItDown ni paquetes de Python. Whisper.cpp, los modelos y FFmpeg también se instalan por separado. Los archivos `LICENSE`, `NOTICE` y otros avisos de cada distribución permanecen en su instalación original.

The installer bundles only MarkFlow binaries, its icon and notices. It does not redistribute a JDK, .NET Framework, Python, MarkItDown or Python packages. Whisper.cpp, models and FFmpeg are also installed separately. Each distribution retains its own license and notice files.

## Dependencias de Python / Python dependencies

Inventario de licencias declarado por los paquetes del entorno de prueba de MarkItDown 0.1.9 con extras. Las versiones y los extras elegidos por cada usuario pueden cambiar la lista. Para consultar los términos completos, revisa los metadatos y archivos de licencia de cada paquete instalado.

License metadata from the MarkItDown 0.1.9 test environment with extras. Versions and selected extras can change this inventory. Consult each installed distribution's metadata and license files for the complete terms.

| Licencias declaradas / Declared licenses | Paquetes / Packages |
| --- | --- |
| MIT / MIT-0 / MIT-CMU | markitdown, azure-ai-contentunderstanding, azure-ai-documentintelligence, azure-core, azure-identity, beautifulsoup4, cffi, charset-normalizer, et_xmlfile, markdownify, msal, msal-extensions, onnxruntime, openpyxl, pdfminer.six, pdfplumber, pillow, PyJWT, pydub, python-pptx, six, soupsieve, urllib3, youtube-transcript-api |
| BSD variants | click, cobble, idna, isodate, lxml, mammoth, olefile, pandas, protobuf, pycparser, SpeechRecognition, xlrd, xlsxwriter |
| Apache 2.0 | flatbuffers, magika, requests, tzdata |
| Apache 2.0 / BSD | cryptography, packaging, pypdfium2 (including third-party notices) |
| PSF | audioop-lts, defusedxml, standard-aifc, standard-chunk, typing_extensions |
| MPL 2.0 | certifi |
| BSD / Apache 2.0 | python-dateutil |
| BSD, MIT, Zlib, CC0 | numpy |

MarkFlow es un proyecto independiente y no es una aplicación oficial de Microsoft. MarkFlow is an independent project and is not an official Microsoft application.
