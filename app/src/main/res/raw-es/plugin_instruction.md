AutoJs6 YOLO NCNN ofrece detección de objetos sin conexión para los scripts de AutoJs6: se pasa una imagen y se obtienen la etiqueta, la confianza y la posición de cada objeto que contiene. La detección la realiza NCNN en un proceso independiente, sin acceso a la red; el plugin no incluye ningún modelo, por lo que hay que preparar un modelo de detección YOLO11.

### Primeros pasos

1. Compruebe que este plugin está activado en el centro de plugins de AutoJs6.
2. Prepare un directorio de modelo con los tres archivos `model.json`, `model.ncnn.param` y `model.ncnn.bin`; la forma de prepararlos se explica en las preguntas frecuentes más abajo.
3. En un script, abra el modelo con `yolo.load` y detecte los objetos de una imagen con `detect`; vea los ejemplos más abajo.

### Uso en scripts

Abrir el modelo, detectar los objetos de una imagen y cerrar el detector al terminar; `component` es siempre el nombre de componente de este plugin:

```js
let detector = yolo.load("./models/yolo11n", {
    component: "io.github.supermonster003.autojs6.plugin.yolo.ncnn/.provider.YoloProviderService",
});
let image = images.read("./bus.jpg");
try {
    detector.detect(image, { confidence: 0.25 }).forEach((d) => {
        console.log(d.label, d.confidence, d.bounds);
    });
} finally {
    image.recycle();
    detector.close();
}
```

Para una detección puntual también se puede llamar a la herramienta de plugin `yolo_detect`, sin gestionar un detector:

```js
let answer = plugins.tools.call("yolo_detect", {
    image: "./bus.jpg",
    model: "./models/yolo11n",
});
answer.result.detections.forEach((d) => console.log(d.label, d.confidence));
```

- Cada detección contiene `label`, `classId`, `confidence` y `bounds` (coordenadas en píxeles de la imagen de entrada).
- Un detector atiende una sola solicitud `detect` a la vez; llame a `close()` para liberarlo cuando ya no se necesite, y también se cierra automáticamente al terminar el script.
- Solo se admiten la inferencia en CPU y los modelos de detección de objetos YOLO11 (detect); la segmentación, la pose, la clasificación y otras tareas no.

### Requisitos

- Android 7.0 o posterior y AutoJs6 6.8.0 o posterior.
- Este plugin y AutoJs6 deben estar firmados con la misma firma, como todas las versiones oficiales.

### Preguntas frecuentes

**Preparación de los archivos del modelo**

Exporte un modelo de detección YOLO11 a NCNN con Ultralytics (`yolo export format=ncnn imgsz=640`) y genere `model.json` a partir de la exportación con la herramienta de la página del proyecto; vea la [guía de conversión de modelos](https://github.com/SuperMonster003/AutoJs6-Plugin-Yolo-NCNN/blob/master/docs/model-conversion.md). El modelo conserva la licencia y las condiciones de uso de su origen.

**Motivos de `YOLO_MODEL_REJECTED`**

`model.json` no coincide con los archivos del modelo (por ejemplo, difieren el tamaño de los archivos, el SHA-256 o la forma de salida), o el modelo no es un modelo de detección YOLO11. Vuelva a exportar el modelo y regenere `model.json` con la herramienta.

**Motivos de `YOLO_PROVIDER_UNAVAILABLE`**

Este plugin no está activado, `component` es incorrecto, o AutoJs6 y este plugin tienen firmas distintas (por ejemplo, un AutoJs6 compilado por uno mismo con el plugin oficial). Active este plugin en el centro de plugins y use versiones con la misma firma.

Todas las opciones y los códigos de error están en el capítulo [Object Detection (YOLO)](https://supermonster003.github.io/AutoJs6-Documentation/#/yolo) de la documentación de AutoJs6, y los requisitos del modelo en la [página del proyecto](https://github.com/SuperMonster003/AutoJs6-Plugin-Yolo-NCNN).
