******

### Historial de versiones

******

# v0.2.1

###### 2026/12/03

* `Mejora` Se reescribieron las instrucciones del Centro de plugins en cuatro partes: primeros pasos, uso en scripts, requisitos y preguntas frecuentes
* `Mejora` Se reemplazaron los enlaces a autojs6.com por sus direcciones en GitHub (el dominio caduca en marzo de 2027)

# v0.2.0

###### 2026/10/16

* `Novedad` Herramienta de plugin yolo_detect, para que MCP, Agent y la API de scripts plugins.tools detecten objetos en una imagen o en la pantalla: recibe una imagen y un directorio de modelo (con model.json, model.ncnn.param y model.ncnn.bin) y devuelve etiquetas, confianzas, cuadros delimitadores y tiempos; las llamadas consecutivas con el mismo modelo no lo vuelven a cargar (requiere AutoJs6 6.8.0 o posterior)
* `Corrección` Cierre inesperado del proceso del plugin al cargar un modelo después de que el servicio del plugin se recreara en segundo plano
* `Dependencia` Se añade el AAR del contrato de herramientas de plugins de AutoJs6 (versión de contrato 1, compilado desde una revisión fija del código fuente de AutoJs6, con longitud y SHA-256 verificados)

# v0.1.4

###### 2026/10/05

* `Mejora` Los iconos del centro de plugins usan los tamaños, posiciones, imágenes claras y oscuras y fondos circulares ajustados en Icon Studio, conservando fuentes y parámetros reproducibles
* `Mejora` Los iconos de información de la aplicación de Android comparten las imágenes y los fondos claros y oscuros de Icon Studio, conservando las imágenes transparentes del centro de plugins y las opciones del lanzador

# v0.1.3

###### 2026/09/19

* `Corrección` Advertencias de lectura de SDK XML v4 con AGP 9.1 y comprobaciones de alineación nativa de APK activadas por error al ensamblar pruebas unitarias JVM, mediante los plugins de compilación compartidos 1.8.3
* `Mejora` compileSdk y targetSdk suben a 37 (Android 17); el comportamiento del plugin no depende del nuevo objetivo

# v0.1.2

###### 2026/09/13

* `Corrección` Las fechas de versión mantienen un formato uniforme en inglés
* `Corrección` Añadir la activación Wake estándar e informar de las ABI nativas del APK instalado con descripciones localizadas completas
* `Mejora` Validación de las versiones, firmas y variantes completas de los APK antes de crear los archivos de descarga
* `Mejora` Ampliar el empaquetado de ABI nativas y los metadatos del complemento a arm64-v8a, armeabi-v7a, x86 y x86_64, con APK universales e individuales coherentes

# v0.1.1

###### 2026/09/13

* `Mejora` Verificación de compilación de la alineación de páginas de 16 KB en bibliotecas nativas de 64 bits, con controles del contrato manifest e informes JSON

# v0.1.0

###### 2026/08/13

* `Aviso` Primera versión (código de versión 2, sin predecesor de código 1); requiere AutoJs6 con código de versión no inferior a 5275 (6.8.0+) firmado con el mismo certificado que el plugin
* `Aviso` Actualmente en fase de preparación privada: la publicación pública y el envío al índice oficial de plugins seguirán al lanzamiento formal del host compatible; el alcance de capacidades es CPU / arm64-v8a / detección de objetos
* `Novedad` La herramienta sin conexión `tools/generate_yolo_ncnn_manifest.py` convierte metadatos NCNN de Ultralytics YOLO11 en `model.json`, valida el perfil fijo de metadatos/etiquetas/grafo y emite hashes de artefactos
* `Novedad` Provider de detección de objetos YOLO aislado en proceso: el proceso separado `:provider` sirve la inferencia `org.autojs.plugin.YOLO` y el descubrimiento `org.autojs.plugin.INFO`, ambos protegidos por el permiso `org.autojs.permission.PLUGIN`
* `Novedad` Backend de inferencia CPU NCNN 20260526 integrado con el decodificador `ultralytics-detect`, compatible con modelos YOLO11 detect y números de clases personalizados declarados por manifiesto (1 a 256)
* `Novedad` Contrato Model Manifest v1 en vigor: la apertura de sesión verifica longitudes declaradas y SHA-256, la ejecución verifica la forma de salida, y las discrepancias se rechazan con códigos de error estables
* `Novedad` Los modelos llegan del host mediante descriptores de solo lectura y toda la apertura comparte una única fecha límite monótona; el APK del plugin no incluye modelos ni realiza llamadas de red
* `Novedad` Protección del ciclo de vida de sesiones: inferencia serial de una petición por sesión (cola cero), detección de muerte del callback, cierre idempotente y liberación diferida de recursos nativos
* `Corrección` Las sesiones de modelo obsoletas se limpian al arrancar, evitando recursos nativos residuales tras una salida anómala del host
* `Mejora` Las compilaciones release y RC TEST-SIGNED pasan por R8 y reducción de recursos, con empaquetado alineado ELF de 16 KiB
* `Mejora` El APK incluye íntegramente las licencias MPL-2.0, Apache-2.0 de Kotlin y NCNN con sus bloqueos de procedencia, más un índice de avisos de terceros
* `Mejora` Nueva puerta sin conexión de fuente/compilación/empaquetado `tools/verify-r6-provider-source.ps1`: rechaza derivas en 22 artefactos README/CHANGELOG generados, parte de fuentes limpias, registra hashes de pruebas y artefactos, y verifica el APK contra una lista blanca de cinco archivos de assets
* `Dependencia` NCNN 20260526 fijado (BSD-3-Clause, con bloqueos de procedencia y hash), Kotlin 2.2.21 y AAR del protocolo YOLO 1.0 (transferidos desde una revisión congelada del código de AutoJs6)
