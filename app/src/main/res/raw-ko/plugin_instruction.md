# AutoJs6 YOLO NCNN

- 런타임 action: `org.autojs.plugin.YOLO`
- 엔진: `yolo`
- 변형: `ncnn`
- 지원 실행 환경: `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`에서 CPU만 사용하는 감지
- 지원 모델 구성: 매니페스트에 선언된 `ultralytics-detect` 디코더를 사용하는 NCNN YOLO11 detect

Vulkan, 다른 ABI, 분할, 자세, OBB, 추적 및 알 수 없는 디코더는 지원하지 않습니다. 선언된 기능을 벗어나는 요청은 알림 없이 다른 방식으로 전환하지 않고 거부됩니다.

모델은 AutoJs6에서 제공하는 외부 리소스이며 이 플러그인에 포함되지 않습니다. 각 모델의 라이선스와 이용 약관을 준수할 책임은 모델 작성자와 사용자에게 있습니다. APK의 기본 소스 세트는 `assets/licenses`와 `assets/third_party/ncnn`에 플러그인의 MPL-2.0 라이선스, 고정된 NCNN 버전의 라이선스 및 출처 정보를 포함합니다. 후보 패키지 검증은 별도로 수행합니다.

이 CPU/arm64 후보 버전 자체가 정식 배포 서명 완료를 의미하지는 않습니다. 16 KiB 페이지 크기의 네이티브 로드와 API 36 arm64 실행 검증은 출시를 차단하지 않는 제한 사항입니다: `NATIVE_LOAD_16K_DEVICE=NOT_RUN_NO_16K_DEVICE` 및 `API36_ARM64_RUNTIME=NOT_RUN_NO_AVAILABLE_ENVIRONMENT`. Provider `0.1.0`의 버전 코드 `2`가 첫 출시이며 이전 버전 코드 `1`은 없습니다. 업그레이드 실행 검증과 버전 롤백은 `NOT_RUN_BY_PRODUCT_DECISION`이며 R6 출시 조건이 아닙니다. 복구는 Provider 비활성화/인덱스 철회 및 버전 코드 `3`의 후속 수정으로 진행합니다. 검증된 아카이브의 정확한 버전 코드 `2`를 다시 설치하는 것은 동일 버전 복구이며 롤백이 아닙니다.
