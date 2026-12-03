AutoJs6 YOLO NCNN 為 AutoJs6 腳本提供離線的目標檢測: 傳入一張圖片, 傳回其中各個目標的標籤, 置信度與位置. 檢測在獨立進程中由 NCNN 完成, 不聯網; 插件不內置模型, 需要自行準備 YOLO11 檢測模型.

### 開始使用

1. 確認 AutoJs6 插件中心裏本插件已啟用.
2. 準備模型目錄, 其中包含 `model.json`, `model.ncnn.param` 與 `model.ncnn.bin` 三個檔案, 準備方法見下文常見問題.
3. 在腳本中用 `yolo.load` 開啟模型, 再用 `detect` 檢測圖片, 範例見下文.

### 在腳本中使用

開啟模型並檢測一張圖片, 用完後關閉檢測器; `component` 固定寫作本插件的組件名:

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

只檢測一次時, 也可以調用插件工具 `yolo_detect`, 無需管理檢測器:

```js
let answer = plugins.tools.call("yolo_detect", {
    image: "./bus.jpg",
    model: "./models/yolo11n",
});
answer.result.detections.forEach((d) => console.log(d.label, d.confidence));
```

- 每項檢測結果包含 `label`, `classId`, `confidence` 與 `bounds` (輸入圖片中的像素坐標).
- 同一個檢測器一次只處理一個 `detect` 請求; 不再使用時調用 `close()` 釋放, 腳本結束時也會自動關閉.
- 只支援 CPU 推理與 YOLO11 目標檢測 (detect) 模型, 不支援分割, 姿態, 分類等任務.

### 運行要求

- Android 7.0 或更高版本, AutoJs6 6.8.0 或更高版本.
- 本插件與 AutoJs6 需使用相同的簽名, 官方發佈的版本均滿足此條件.

### 常見問題

**模型檔案的準備方法**

用 Ultralytics 把 YOLO11 檢測模型導出為 NCNN 格式 (`yolo export format=ncnn imgsz=640`), 再用項目主頁提供的工具從導出結果生成 `model.json`, 詳見 [模型轉換指南](https://github.com/SuperMonster003/AutoJs6-Plugin-Yolo-NCNN/blob/master/docs/model-conversion.md). 模型保留其來源的授權與使用條件.

**報告 `YOLO_MODEL_REJECTED` 的原因**

`model.json` 與模型檔案不一致 (例如檔案長度, SHA-256 或輸出形狀不符), 或模型不是 YOLO11 檢測模型. 重新導出模型後, 用工具重新生成 `model.json`.

**報告 `YOLO_PROVIDER_UNAVAILABLE` 的原因**

本插件未啟用, `component` 寫錯, 或 AutoJs6 與本插件的簽名不同 (例如自行構建的 AutoJs6 搭配官方插件). 在插件中心啟用本插件, 並使用簽名一致的版本.

完整的參數與錯誤代碼見 AutoJs6 文檔的 [目標檢測 (YOLO)](https://supermonster003.github.io/AutoJs6-Documentation/#/yolo) 章節, 模型要求見 [項目主頁](https://github.com/SuperMonster003/AutoJs6-Plugin-Yolo-NCNN).
