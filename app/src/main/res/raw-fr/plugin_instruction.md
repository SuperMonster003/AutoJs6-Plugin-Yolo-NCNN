AutoJs6 YOLO NCNN fournit une détection d'objets hors ligne aux scripts AutoJs6: passez une image et obtenez l'étiquette, la confiance et la position de chaque objet qu'elle contient. La détection est effectuée par NCNN dans un processus séparé, sans accès réseau; le plugin n'inclut aucun modèle, il faut donc préparer un modèle de détection YOLO11.

### Prise en main

1. Vérifiez que ce plugin est activé dans le centre des plugins d'AutoJs6.
2. Préparez un répertoire de modèle contenant les trois fichiers `model.json`, `model.ncnn.param` et `model.ncnn.bin`; la préparation est décrite dans les questions fréquentes ci-dessous.
3. Dans un script, ouvrez le modèle avec `yolo.load`, puis détectez les objets d'une image avec `detect`; voir les exemples ci-dessous.

### Utilisation dans les scripts

Ouvrir le modèle, détecter les objets d'une image et fermer le détecteur ensuite; `component` est toujours le nom de composant de ce plugin:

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

Pour une détection ponctuelle, l'outil de plugin `yolo_detect` peut aussi être appelé sans gérer de détecteur:

```js
let answer = plugins.tools.call("yolo_detect", {
    image: "./bus.jpg",
    model: "./models/yolo11n",
});
answer.result.detections.forEach((d) => console.log(d.label, d.confidence));
```

- Chaque détection contient `label`, `classId`, `confidence` et `bounds` (coordonnées en pixels dans l'image d'entrée).
- Un détecteur traite une seule requête `detect` à la fois; appelez `close()` pour le libérer lorsqu'il n'est plus utile, et il est aussi fermé automatiquement à la fin du script.
- Seuls l'inférence sur CPU et les modèles de détection d'objets YOLO11 (detect) sont pris en charge; la segmentation, la pose, la classification et les autres tâches ne le sont pas.

### Prérequis

- Android 7.0 ou version ultérieure et AutoJs6 6.8.0 ou version ultérieure.
- Ce plugin et AutoJs6 doivent être signés avec la même signature, ce qui est le cas de toutes les versions officielles.

### Questions fréquentes

**Préparation des fichiers du modèle**

Exportez un modèle de détection YOLO11 au format NCNN avec Ultralytics (`yolo export format=ncnn imgsz=640`), puis générez `model.json` à partir de l'export avec l'outil fourni sur la page du projet; voir le [guide de conversion des modèles](https://github.com/SuperMonster003/AutoJs6-Plugin-Yolo-NCNN/blob/master/docs/model-conversion.md). Le modèle conserve la licence et les conditions d'utilisation de sa source.

**Causes de `YOLO_MODEL_REJECTED`**

`model.json` ne correspond pas aux fichiers du modèle (par exemple la taille des fichiers, le SHA-256 ou la forme de sortie diffère), ou le modèle n'est pas un modèle de détection YOLO11. Exportez de nouveau le modèle, puis régénérez `model.json` avec l'outil.

**Causes de `YOLO_PROVIDER_UNAVAILABLE`**

Ce plugin n'est pas activé, `component` est erroné, ou AutoJs6 et ce plugin ne sont pas signés de la même façon (par exemple un AutoJs6 compilé soi-même avec le plugin officiel). Activez ce plugin dans le centre des plugins et utilisez des versions de même signature.

Toutes les options et tous les codes d'erreur figurent dans le chapitre [Object Detection (YOLO)](https://supermonster003.github.io/AutoJs6-Documentation/#/yolo) de la documentation AutoJs6, et les exigences relatives aux modèles sur la [page du projet](https://github.com/SuperMonster003/AutoJs6-Plugin-Yolo-NCNN).
