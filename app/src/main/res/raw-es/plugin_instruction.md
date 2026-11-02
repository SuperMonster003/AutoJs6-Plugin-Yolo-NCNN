# AutoJs6 YOLO NCNN

- Acción de ejecución: `org.autojs.plugin.YOLO`
- Motor: `yolo`
- Variante: `ncnn`
- Ejecución compatible: detección solo con CPU en `arm64-v8a`, `armeabi-v7a`, `x86` y `x86_64`
- Perfil de modelo compatible: NCNN YOLO11 detect con el decodificador `ultralytics-detect` declarado en el manifiesto

No se admiten Vulkan, otras ABI, segmentación, pose, OBB, seguimiento ni decodificadores desconocidos. Las solicitudes que exceden las capacidades declaradas se rechazan sin recurrir silenciosamente a otra opción.

Los modelos son recursos externos proporcionados por AutoJs6 y no se incluyen en este plugin. Los autores y usuarios siguen siendo responsables de la licencia y las condiciones de uso de cada modelo. El conjunto principal de fuentes del APK contiene la licencia MPL-2.0 del plugin y la licencia y procedencia de la versión fijada de NCNN en `assets/licenses` y `assets/third_party/ncnn`; el empaquetado candidato se verifica por separado.

Este candidato CPU/arm64 no acredita por sí solo la firma de producción. La carga nativa con páginas de 16 KiB y la ejecución arm64 en API 36 son limitaciones no bloqueantes: `NATIVE_LOAD_16K_DEVICE=NOT_RUN_NO_16K_DEVICE` y `API36_ARM64_RUNTIME=NOT_RUN_NO_AVAILABLE_ENVIRONMENT`. Provider `0.1.0`, código de versión `2`, es la primera publicación y no tiene un predecesor con código `1`; la validación de actualizaciones en ejecución y la reversión de versión figuran como `NOT_RUN_BY_PRODUCT_DECISION`, no como requisitos de publicación R6. La recuperación utiliza la desactivación de Provider/la retirada del índice y una corrección posterior con código `3`. Reinstalar el archivo verificado del código exacto `2` es una recuperación de la misma versión, no una reversión.
