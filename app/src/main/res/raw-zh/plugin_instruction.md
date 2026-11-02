# AutoJs6 YOLO NCNN

- 运行时 action: `org.autojs.plugin.YOLO`
- 引擎: `yolo`
- 变体: `ncnn`
- 支持的运行方式: 在 `arm64-v8a`, `armeabi-v7a`, `x86` 和 `x86_64` 上仅使用 CPU 进行检测
- 支持的模型配置: 使用清单声明的 `ultralytics-detect` 解码器的 NCNN YOLO11 detect

不支持 Vulkan, 其他 ABI, 分割, 姿态, OBB, 跟踪和未知解码器. 超出声明能力的请求会被拒绝, 不会静默回退.

模型是 AutoJs6 提供的外部资源, 不包含在本插件中. 模型作者和使用者仍须负责遵守各模型的许可和使用条款. APK 主源码集在 `assets/licenses` 和 `assets/third_party/ncnn` 中包含插件的 MPL-2.0 许可证, 以及固定版本 NCNN 的许可证和来源信息; 候选包的打包验证单独进行.

这个 CPU/arm64 候选版本本身不代表已完成生产签名. 16 KiB 页大小的原生库加载和 API 36 arm64 运行时验证是非阻塞限制: `NATIVE_LOAD_16K_DEVICE=NOT_RUN_NO_16K_DEVICE` 和 `API36_ARM64_RUNTIME=NOT_RUN_NO_AVAILABLE_ENVIRONMENT`. Provider `0.1.0` 版本号 `2` 是首次发布, 没有版本号 `1` 的前身; 升级运行时验证和版本回退标记为 `NOT_RUN_BY_PRODUCT_DECISION`, 不属于 R6 发布门禁. 恢复方式是禁用 Provider/从索引撤下, 再以版本号 `3` 发布向前修复. 重新安装已验证归档的确切版本号 `2` 属于同版本恢复, 不是回退.
