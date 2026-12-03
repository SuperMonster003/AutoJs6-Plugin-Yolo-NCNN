AutoJs6 YOLO NCNN 플러그인은 AutoJs6 스크립트에 오프라인 객체 탐지를 제공합니다. 이미지를 전달하면 그 안의 각 객체의 라벨, 신뢰도, 위치를 반환합니다. 탐지는 독립된 프로세스에서 NCNN이 수행하며 네트워크에 연결하지 않습니다. 플러그인에는 모델이 포함되어 있지 않으므로 YOLO11 탐지 모델을 직접 준비해야 합니다.

### 시작하기

1. AutoJs6 플러그인 센터에서 이 플러그인이 사용 설정되어 있는지 확인합니다.
2. `model.json`, `model.ncnn.param`, `model.ncnn.bin` 세 파일이 들어 있는 모델 디렉터리를 준비합니다. 준비 방법은 아래 자주 묻는 질문을 참고하세요.
3. 스크립트에서 `yolo.load`로 모델을 열고 `detect`로 이미지를 탐지합니다. 예시는 아래를 참고하세요.

### 스크립트에서 사용하기

모델을 열어 이미지 한 장을 탐지하고, 다 쓰면 탐지기를 닫습니다. `component`에는 항상 이 플러그인의 컴포넌트 이름을 씁니다:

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

한 번만 탐지할 때는 탐지기를 관리하지 않고 플러그인 도구 `yolo_detect`를 호출할 수도 있습니다:

```js
let answer = plugins.tools.call("yolo_detect", {
    image: "./bus.jpg",
    model: "./models/yolo11n",
});
answer.result.detections.forEach((d) => console.log(d.label, d.confidence));
```

- 각 탐지 결과에는 `label`, `classId`, `confidence`, `bounds` (입력 이미지의 픽셀 좌표)가 들어 있습니다.
- 하나의 탐지기는 한 번에 하나의 `detect` 요청만 처리합니다. 더 이상 쓰지 않으면 `close()`로 해제하며, 스크립트가 끝날 때도 자동으로 닫힙니다.
- CPU 추론과 YOLO11 객체 탐지 (detect) 모델만 지원하며, 분할, 자세 추정, 분류 등의 작업은 지원하지 않습니다.

### 요구 사항

- Android 7.0 이상, AutoJs6 6.8.0 이상.
- 이 플러그인과 AutoJs6는 같은 서명이어야 하며, 공식 릴리스는 모두 이 조건을 충족합니다.

### 자주 묻는 질문

**모델 파일 준비 방법**

Ultralytics로 YOLO11 탐지 모델을 NCNN 형식으로 내보낸 다음 (`yolo export format=ncnn imgsz=640`), 프로젝트 홈페이지의 도구로 내보낸 결과에서 `model.json`을 생성합니다. 자세한 내용은 [모델 변환 가이드](https://github.com/SuperMonster003/AutoJs6-Plugin-Yolo-NCNN/blob/master/docs/model-conversion.md)를 참고하세요. 모델에는 원래 출처의 라이선스와 이용 조건이 그대로 적용됩니다.

**`YOLO_MODEL_REJECTED`가 보고되는 이유**

`model.json`이 모델 파일과 일치하지 않거나 (파일 길이, SHA-256 또는 출력 형태가 다름), 모델이 YOLO11 탐지 모델이 아닌 경우입니다. 모델을 다시 내보낸 뒤 도구로 `model.json`을 다시 생성하세요.

**`YOLO_PROVIDER_UNAVAILABLE`이 보고되는 이유**

이 플러그인이 사용 설정되지 않았거나, `component`가 잘못되었거나, AutoJs6와 이 플러그인의 서명이 다른 경우입니다 (직접 빌드한 AutoJs6와 공식 플러그인의 조합 등). 플러그인 센터에서 이 플러그인을 사용 설정하고 서명이 같은 버전을 사용하세요.

모든 옵션과 오류 코드는 AutoJs6 문서의 [Object Detection (YOLO)](https://supermonster003.github.io/AutoJs6-Documentation/#/yolo) 장을, 모델 요구 사항은 [프로젝트 홈페이지](https://github.com/SuperMonster003/AutoJs6-Plugin-Yolo-NCNN)를 참고하세요.
