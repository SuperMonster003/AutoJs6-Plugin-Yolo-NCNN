# AutoJs6 YOLO NCNN

- 執行時期 action: `org.autojs.plugin.YOLO`
- 引擎: `yolo`
- 變體: `ncnn`
- 支援的執行方式: 在 `arm64-v8a`, `armeabi-v7a`, `x86` 和 `x86_64` 上僅使用 CPU 進行偵測
- 支援的模型設定: 使用資訊清單宣告的 `ultralytics-detect` 解碼器的 NCNN YOLO11 detect

不支援 Vulkan, 其他 ABI, 分割, 姿態, OBB, 追蹤和未知解碼器. 超出宣告能力的請求會被拒絕, 不會無提示地退回其他方式.

模型是 AutoJs6 提供的外部資源, 不包含在本外掛中. 模型作者和使用者仍須負責遵守各模型的授權和使用條款. APK 主原始碼集在 `assets/licenses` 和 `assets/third_party/ncnn` 中包含外掛的 MPL-2.0 授權條款, 以及固定版本 NCNN 的授權條款和來源資訊; 候選套件的封裝驗證獨立進行.

這個 CPU/arm64 候選版本本身不代表已完成正式簽署. 16 KiB 頁面大小的原生程式庫載入和 API 36 arm64 執行時期驗證是非阻塞限制: `NATIVE_LOAD_16K_DEVICE=NOT_RUN_NO_16K_DEVICE` 和 `API36_ARM64_RUNTIME=NOT_RUN_NO_AVAILABLE_ENVIRONMENT`. Provider `0.1.0` 版本代碼 `2` 是首次發佈, 沒有版本代碼 `1` 的前身; 升級執行時期驗證和版本回復標記為 `NOT_RUN_BY_PRODUCT_DECISION`, 不屬於 R6 發佈門檻. 復原方式是停用 Provider/從索引撤下, 再以版本代碼 `3` 發佈向前修正. 重新安裝已驗證封存的確切版本代碼 `2` 屬於同版本復原, 不是版本回復.
