AutoJs6 YOLO NCNN 為 AutoJs6 指令碼提供離線的物件偵測: 傳入一張圖片, 傳回其中各個物件的標籤, 信賴度與位置. 偵測在獨立程序中由 NCNN 完成, 不連網; 外掛不內建模型, 需要自行準備 YOLO11 偵測模型.

### 開始使用

1. 確認 AutoJs6 外掛中心裡本外掛已啟用.
2. 準備模型目錄, 其中包含 `model.json`, `model.ncnn.param` 與 `model.ncnn.bin` 三個檔案, 準備方法見下文常見問題.
3. 在指令碼中用 `yolo.load` 開啟模型, 再用 `detect` 偵測圖片, 範例見下文.

### 在指令碼中使用

開啟模型並偵測一張圖片, 用完後關閉偵測器; `component` 固定寫作本外掛的元件名稱:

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

只偵測一次時, 也可以呼叫外掛工具 `yolo_detect`, 無需管理偵測器:

```js
let answer = plugins.tools.call("yolo_detect", {
    image: "./bus.jpg",
    model: "./models/yolo11n",
});
answer.result.detections.forEach((d) => console.log(d.label, d.confidence));
```

- 每項偵測結果包含 `label`, `classId`, `confidence` 與 `bounds` (輸入圖片中的像素座標).
- 同一個偵測器一次只處理一個 `detect` 請求; 不再使用時呼叫 `close()` 釋放, 指令碼結束時也會自動關閉.
- 只支援 CPU 推論與 YOLO11 物件偵測 (detect) 模型, 不支援分割, 姿態, 分類等任務.

### 執行需求

- Android 7.0 或更高版本, AutoJs6 6.8.0 或更高版本.
- 本外掛與 AutoJs6 需使用相同的簽章, 官方發布的版本均符合此條件.

### 常見問題

**模型檔案的準備方法**

用 Ultralytics 把 YOLO11 偵測模型匯出為 NCNN 格式 (`yolo export format=ncnn imgsz=640`), 再用專案主頁提供的工具從匯出結果產生 `model.json`, 詳見 [模型轉換指南](https://github.com/SuperMonster003/AutoJs6-Plugin-Yolo-NCNN/blob/master/docs/model-conversion.md). 模型保留其來源的授權與使用條件.

**回報 `YOLO_MODEL_REJECTED` 的原因**

`model.json` 與模型檔案不一致 (例如檔案長度, SHA-256 或輸出形狀不符), 或模型不是 YOLO11 偵測模型. 重新匯出模型後, 用工具重新產生 `model.json`.

**回報 `YOLO_PROVIDER_UNAVAILABLE` 的原因**

本外掛未啟用, `component` 寫錯, 或 AutoJs6 與本外掛的簽章不同 (例如自行建置的 AutoJs6 搭配官方外掛). 在外掛中心啟用本外掛, 並使用簽章一致的版本.

完整的參數與錯誤代碼見 AutoJs6 文件的 [物件偵測 (YOLO)](https://supermonster003.github.io/AutoJs6-Documentation/#/yolo) 章節, 模型需求見 [專案主頁](https://github.com/SuperMonster003/AutoJs6-Plugin-Yolo-NCNN).
