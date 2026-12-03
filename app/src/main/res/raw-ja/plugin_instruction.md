AutoJs6 YOLO NCNN は, AutoJs6 のスクリプトにオフラインの物体検出を提供します. 画像を渡すと, 画像内の各物体のラベル, 信頼度, 位置を返します. 検出は独立したプロセスで NCNN が行い, ネットワークには接続しません. プラグインにモデルは含まれていないため, YOLO11 の検出モデルを用意する必要があります.

### はじめに

1. AutoJs6 のプラグインセンターでこのプラグインが有効になっていることを確認します.
2. `model.json`, `model.ncnn.param`, `model.ncnn.bin` の 3 つのファイルを含むモデルディレクトリを用意します. 用意の方法は下記のよくある質問を参照してください.
3. スクリプトで `yolo.load` を使ってモデルを開き, `detect` で画像を検出します. 例は下記を参照してください.

### スクリプトでの使い方

モデルを開いて画像を 1 枚検出し, 使い終わったら検出器を閉じます. `component` には常にこのプラグインのコンポーネント名を指定します:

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

1 回だけ検出する場合は, 検出器を管理せずにプラグインツール `yolo_detect` を呼び出すこともできます:

```js
let answer = plugins.tools.call("yolo_detect", {
    image: "./bus.jpg",
    model: "./models/yolo11n",
});
answer.result.detections.forEach((d) => console.log(d.label, d.confidence));
```

- 各検出結果には `label`, `classId`, `confidence`, `bounds` (入力画像内のピクセル座標) が含まれます.
- 1 つの検出器が同時に処理できる `detect` 要求は 1 つだけです. 不要になったら `close()` で解放してください. スクリプトの終了時にも自動的に閉じられます.
- CPU での推論と YOLO11 の物体検出 (detect) モデルのみに対応しており, セグメンテーション, 姿勢推定, 分類などのタスクには対応していません.

### 動作要件

- Android 7.0 以降, AutoJs6 6.8.0 以降.
- このプラグインと AutoJs6 は同じ署名である必要があります. 公式リリースはすべてこの条件を満たしています.

### よくある質問

**モデルファイルの用意の方法**

Ultralytics で YOLO11 の検出モデルを NCNN 形式にエクスポートし (`yolo export format=ncnn imgsz=640`), プロジェクトページのツールでエクスポート結果から `model.json` を生成します. 詳しくは [モデル変換ガイド](https://github.com/SuperMonster003/AutoJs6-Plugin-Yolo-NCNN/blob/master/docs/model-conversion.md) を参照してください. モデルには入手元のライセンスと利用条件が引き続き適用されます.

**`YOLO_MODEL_REJECTED` が報告される理由**

`model.json` とモデルファイルが一致していない (ファイルサイズ, SHA-256 または出力形状が異なる) か, モデルが YOLO11 の検出モデルではありません. モデルをエクスポートし直し, ツールで `model.json` を再生成してください.

**`YOLO_PROVIDER_UNAVAILABLE` が報告される理由**

このプラグインが有効になっていない, `component` が間違っている, または AutoJs6 とこのプラグインの署名が異なる (自分でビルドした AutoJs6 と公式プラグインの組み合わせなど) ことが原因です. プラグインセンターでこのプラグインを有効にし, 署名が同じバージョンを使ってください.

すべてのオプションとエラーコードは AutoJs6 ドキュメントの [Object Detection (YOLO)](https://supermonster003.github.io/AutoJs6-Documentation/#/yolo) の章, モデルの要件は [プロジェクトページ](https://github.com/SuperMonster003/AutoJs6-Plugin-Yolo-NCNN) を参照してください.
