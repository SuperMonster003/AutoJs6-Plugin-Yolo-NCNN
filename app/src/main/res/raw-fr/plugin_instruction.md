# AutoJs6 YOLO NCNN

- Action d'exécution: `org.autojs.plugin.YOLO`
- Moteur: `yolo`
- Variante: `ncnn`
- Exécution prise en charge: détection sur CPU uniquement pour `arm64-v8a`, `armeabi-v7a`, `x86` et `x86_64`
- Profil de modèle pris en charge: NCNN YOLO11 detect avec le décodeur `ultralytics-detect` déclaré dans le manifeste

Vulkan, les autres ABI, la segmentation, la pose, OBB, le suivi et les décodeurs inconnus ne sont pas pris en charge. Les requêtes dépassant les capacités déclarées sont rejetées sans repli silencieux.

Les modèles sont des ressources externes fournies par AutoJs6 et ne sont pas inclus dans ce plugin. Leurs auteurs et utilisateurs restent responsables du respect de la licence et des conditions d'utilisation de chaque modèle. Le jeu de sources principal de l'APK contient la licence MPL-2.0 du plugin ainsi que la licence et la provenance de la version figée de NCNN dans `assets/licenses` et `assets/third_party/ncnn`; le paquet candidat est vérifié séparément.

Ce candidat CPU/arm64 ne garantit pas à lui seul une signature de production. Le chargement natif avec des pages de 16 KiB et l'exécution arm64 sur API 36 constituent des limitations non bloquantes: `NATIVE_LOAD_16K_DEVICE=NOT_RUN_NO_16K_DEVICE` et `API36_ARM64_RUNTIME=NOT_RUN_NO_AVAILABLE_ENVIRONMENT`. Provider `0.1.0`, code de version `2`, est la première publication et n'a pas de prédécesseur de code `1`; la validation des mises à niveau en exécution et le retour de version sont marqués `NOT_RUN_BY_PRODUCT_DECISION` et ne sont pas des critères de publication R6. La récupération repose sur la désactivation de Provider/le retrait de l'index, puis sur un correctif de code de version `3`. Réinstaller l'archive vérifiée du code exact `2` est une récupération à version identique, pas un retour de version.
