AutoJs6 YOLO NCNN 为 AutoJs6 脚本提供离线的目标检测: 传入一张图片, 返回其中各个目标的标签, 置信度与位置. 检测在独立进程中由 NCNN 完成, 不联网; 插件不内置模型, 需要自行准备 YOLO11 检测模型.

### 开始使用

1. 确认 AutoJs6 插件中心里本插件已启用.
2. 准备模型目录, 其中包含 `model.json`, `model.ncnn.param` 与 `model.ncnn.bin` 三个文件, 准备方法见下文常见问题.
3. 在脚本中用 `yolo.load` 打开模型, 再用 `detect` 检测图片, 示例见下文.

### 在脚本中使用

打开模型并检测一张图片, 用完后关闭检测器; `component` 固定写作本插件的组件名:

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

只检测一次时, 也可以调用插件工具 `yolo_detect`, 无需管理检测器:

```js
let answer = plugins.tools.call("yolo_detect", {
    image: "./bus.jpg",
    model: "./models/yolo11n",
});
answer.result.detections.forEach((d) => console.log(d.label, d.confidence));
```

- 每项检测结果包含 `label`, `classId`, `confidence` 与 `bounds` (输入图片中的像素坐标).
- 同一个检测器一次只处理一个 `detect` 请求; 不再使用时调用 `close()` 释放, 脚本结束时也会自动关闭.
- 只支持 CPU 推理与 YOLO11 目标检测 (detect) 模型, 不支持分割, 姿态, 分类等任务.

### 运行要求

- Android 7.0 或更高版本, AutoJs6 6.8.0 或更高版本.
- 本插件与 AutoJs6 需使用相同的签名, 官方发布的版本均满足此条件.

### 常见问题

**模型文件的准备方法**

用 Ultralytics 把 YOLO11 检测模型导出为 NCNN 格式 (`yolo export format=ncnn imgsz=640`), 再用项目主页提供的工具从导出结果生成 `model.json`, 详见 [模型转换指南](https://github.com/SuperMonster003/AutoJs6-Plugin-Yolo-NCNN/blob/master/docs/model-conversion.md). 模型保留其来源的许可与使用条件.

**报告 `YOLO_MODEL_REJECTED` 的原因**

`model.json` 与模型文件不一致 (例如文件长度, SHA-256 或输出形状不符), 或模型不是 YOLO11 检测模型. 重新导出模型后, 用工具重新生成 `model.json`.

**报告 `YOLO_PROVIDER_UNAVAILABLE` 的原因**

本插件未启用, `component` 写错, 或 AutoJs6 与本插件的签名不同 (例如自行构建的 AutoJs6 搭配官方插件). 在插件中心启用本插件, 并使用签名一致的版本.

完整的参数与错误代码见 AutoJs6 文档的 [目标检测 (YOLO)](https://supermonster003.github.io/AutoJs6-Documentation/#/yolo) 章节, 模型要求见 [项目主页](https://github.com/SuperMonster003/AutoJs6-Plugin-Yolo-NCNN).
