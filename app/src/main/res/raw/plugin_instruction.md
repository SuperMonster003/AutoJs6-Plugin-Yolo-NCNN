AutoJs6 YOLO NCNN provides offline object detection for AutoJs6 scripts: pass in an image and get back the label, confidence and position of each object in it. Detection runs with NCNN in a separate process without network access; the plugin includes no model, so a YOLO11 detection model has to be prepared.

### Getting started

1. Make sure this plugin is enabled in the AutoJs6 Plugin Center.
2. Prepare a model directory containing the three files `model.json`, `model.ncnn.param` and `model.ncnn.bin`; see the FAQ below for how to prepare them.
3. In a script, open the model with `yolo.load`, then detect objects in an image with `detect`; see the examples below.

### Using it in scripts

Open the model, detect objects in an image and close the detector when done; `component` is always the component name of this plugin:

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

For a one-off detection, the plugin tool `yolo_detect` can also be called without managing a detector:

```js
let answer = plugins.tools.call("yolo_detect", {
    image: "./bus.jpg",
    model: "./models/yolo11n",
});
answer.result.detections.forEach((d) => console.log(d.label, d.confidence));
```

- Each detection contains `label`, `classId`, `confidence` and `bounds` (pixel coordinates in the input image).
- A detector handles one `detect` request at a time; call `close()` to release it when it is no longer needed, and it is also closed automatically when the script ends.
- Only CPU inference and YOLO11 object detection (detect) models are supported; segmentation, pose, classification and other tasks are not.

### Requirements

- Android 7.0 or later and AutoJs6 6.8.0 or later.
- This plugin and AutoJs6 must be signed with the same signature, which all official releases are.

### FAQ

**Preparing the model files**

Export a YOLO11 detection model to NCNN with Ultralytics (`yolo export format=ncnn imgsz=640`), then generate `model.json` from the export with the tool on the project homepage; see the [model conversion guide](https://github.com/SuperMonster003/AutoJs6-Plugin-Yolo-NCNN/blob/master/docs/model-conversion.md). The model keeps the license and terms of use of its source.

**Causes of `YOLO_MODEL_REJECTED`**

`model.json` does not match the model files (for example the file length, SHA-256 or output shape differs), or the model is not a YOLO11 detection model. Export the model again and regenerate `model.json` with the tool.

**Causes of `YOLO_PROVIDER_UNAVAILABLE`**

This plugin is not enabled, `component` is wrong, or AutoJs6 and this plugin are signed differently (for example a self-built AutoJs6 with the official plugin). Enable this plugin in the Plugin Center and use versions with the same signature.

See the [Object Detection (YOLO)](https://supermonster003.github.io/AutoJs6-Documentation/#/yolo) chapter of the AutoJs6 documentation for all options and error codes, and the [project homepage](https://github.com/SuperMonster003/AutoJs6-Plugin-Yolo-NCNN) for the model requirements.
