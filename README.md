# Luma Camera

一款**扁平化、类谷歌相机**的 Android 原生相机 App，主打更易操作：

- **真实镜头锁定**：每个物理镜头（广角/主摄/长焦，按设备实际镜头枚举）用 `CameraSelector.setPhysicalCameraId` 绑定；锁定后任何变焦都是**数码裁切**。
- **变焦档位只显示真实 × 值**（由焦距测量而来），不假设镜头名称。
- **12 款预设滤镜**（风景/人像/黑白/暖阳/冷调/复古/胶片/霓虹/清新/黄昏/戏剧/鲜艳）：实时预览 + 同一矩阵烘焙进 JPEG。
- **EXIF 详情**：设备/时间/分辨率/光圈/快门/ISO/焦距/35mm 等效/镜头/白平衡/闪光/GPS/文件大小。
- **算法优化**：低延迟拍摄（`CAPTURE_MODE_MINIMIZE_LATENCY`）、全尺寸 JPEG 95、后台线程滤镜烘焙、夜景低光 Boost、3 档模式（自动/夜景/镜头）。
- **类谷歌相机交互**：垂直滑动无级变焦（锁定镜头数码裁切）、顶部最近照片缩略图（点击进图库）、拍摄快门闪光反馈。
- **模拟器实测**：Android 15 (API 35) 模拟器已从工作区内 AVD 启动，app 渲染正常、拍照落盘 `Pictures/Luma/`、EXIF 可读、无崩溃。

## 技术栈

- Kotlin + Jetpack Compose（Material3，扁平主题：墨黑/奶油白/珊瑚橙）
- CameraX 1.5.3（camera-core / camera2 / lifecycle / view）
- ExifInterface、Coil、Coroutines
- minSdk 29 · targetSdk 36 · compileSdk 36
- 本地已验证：`assembleDebug` + `testDebugUnitTest`（9 个单测）+ `lintDebug` 全部通过

## 构建

```bash
./gradlew assembleDebug        # 调试 APK
./gradlew testDebugUnitTest    # 单元测试
./gradlew assembleRelease      # 发布 APK（需签名环境变量）
```

签名环境变量（本地或 CI Secrets）：
`LUMA_KEYSTORE_FILE` / `LUMA_KEYSTORE_PASSWORD` / `LUMA_KEY_ALIAS` / `LUMA_KEY_PASSWORD`；
CI 用 `LUMA_KEYSTORE_BASE64` 传入密钥库内容。

## CI/CD

- `.github/workflows/ci.yml`：push/PR 跑单测 + 构建，上传 debug APK artifact。
- `.github/workflows/release.yml`：打 `v*` tag 触发，签名构建并发布到 GitHub Release。

> ✅ 当前状态：GitHub Actions CI 已在 [hzr12/luma-camera](https://github.com/hzr12/luma-camera) 通过（单元测试 + 构建 + debug APK artifact）。

## 目录

```
app/src/main/java/io/github/hzr12/luma/
├─ core/     model · filter · exif · media
├─ camera/   CameraSession · LensScanner
└─ ui/       theme · capture · exif · gallery
docs/        PLAN.md · research/（调研文档）
```

## 调研

见 `docs/research/market-and-tech.md`：谷歌相机/市面相机 App 产品调研 + CameraX 镜头锁定与数码裁切技术验证。

## 许可证

MIT（本项目不包含任何 Google / 厂商的商标或素材）。
