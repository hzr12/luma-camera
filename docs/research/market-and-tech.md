# Luma Camera 调研：市场与谷歌相机 + CameraX 技术验证

> 访问日期 2026-12-25。所有外部信息为网络公开资料；引用处标注来源。

## 1. 谷歌相机（Pixel Camera）值得学习的点

来源：[Google Pixel Camera Features](https://store.google.com/us/magazine/pixel-camera-features?hl=en-US)、[Pixel Camera Help — Take high quality photos](https://support.google.com/pixelcamera/answer/14106982?hl=en)、[AndroidAuthority Google Camera 特性综述](https://www.androidauthority.com/google-camera-3365224/)

- **场景化拍摄**：Night Sight（夜景）、Real Tone（肤色）、Best Take（合影最佳表情）、Magic Eraser / Magic Editor（编辑，属 Google Photos）。
- **Pro 控制**：Pixel 8 Pro 起的 Pro Controls 可调白平衡/对焦/快门/ISO；50MP 高分辨率仅 Pro 机型（Pixel 8 Pro / 9 Pro / 10 Pro 系列）。
- **变焦与镜头**：Pixel 10 引入 Pro Res Zoom（AI 超分变焦）与 Auto Best Take；变焦滑轨默认按倍率呈现，镜头自动切换。
- **交互**：竖向滑动切换模式、隐藏式设置、顶部常用开关。

### 我们学什么、不抄什么
- 学：暗光/人像/风景的场景化曝光策略；"所见即所得"的实时预览；零层级操作。
- 不抄：AI 超分/计算摄影品牌名（Pro Res Zoom、Night Sight 等）；不宣称未提供的 AI 功能。本项目滤镜为确定性色彩矩阵，诚实可预期。

## 2. 市面相机 App 对比

| 产品 | 亮点 | 对我们启发 |
|---|---|---|
| iPhone 相机 | Photographic Styles（拍摄时风格预设）、滤镜、EXIF 查看（照片→编辑→信息） | 拍摄时预设滤镜 = 我们 12 款滤镜 |
| 三星 Camera / Expert RAW | Pro 模式全手动、镜头选择、RAW | 镜头手动选择 |
| 小米 HyperOS 相机 | 徕卡色彩、快捷模式条 | 模式条易用 |
| Halide | 镜头选择器（显示镜头而非倍率）、RAW、Process Zero | 镜头锁定 UI 参考 |
| ProCamera / Moment | 手动控制、第三方镜头 | 专业但不扁平 |
| Open Camera | 开源、EXIF 全、变焦 | 开源心态 + EXIF 透明 |
| GCam 移植版（BSG/LMC 等） | 谷歌算法移植 | 证明算法重要，但我们不移植 |

来源：Apple 用户指南 "Photographic Styles" 与 "View photo metadata"、Halide 官网（halide.cam）、Open Camera 文档（sourceforge）。第三方细节以官网为准，未逐一验证处不展开。

## 3. CameraX 技术验证（对照 camera-core 1.5.3 源码）

### 3.1 镜头锁定 = `setPhysicalCameraId`

`CameraSelector.Builder().setPhysicalCameraId(String)`（[CameraSelector 源码](https://developer.android.com/reference/androidx/camera/core/CameraSelector.Builder)）：

> 打开单个物理镜头时，只需在 CameraSelector 设置 physical camera id 并绑定生命周期，CameraX 所有功能正常工作。

绑定后内部对所有 UseCase（Preview/ImageCapture）设置 `OutputConfiguration.setPhysicalCameraId`（源码 `Camera2SessionOptionUnpacker` / `CaptureSession` 中确认）。物理镜头 id 从 `LOGICAL_MULTI_CAMERA_PHYSICAL_IDS` 特性读取。

### 3.2 锁定后变焦 = 数码裁切

- Android R+：`AndroidRZoomImpl` 直接写 `CaptureRequest.CONTROL_ZOOM_RATIO`，camera2 层面 zoom ratio > 1 即 sensor crop，无镜头切换。
- 旧设备：`CropRegionZoomImpl` 用 `SCALER_AVAILABLE_MAX_DIGITAL_ZOOM` 上限，`SCALER_CROP_REGION` 实现裁切。
- 结论：**锁定物理镜头后 `setZoomRatio` 永远是纯数码裁切**，满足"无论放大多少"。

### 3.3 内在变焦（intrinsic zoom）

- `CameraInfo.getIntrinsicZoomRatio()` 对物理 CameraInfo 会抛 `UnsupportedOperationException`（源码 `Camera2PhysicalCameraInfoImpl`），因此用**焦距比**：主摄锚定 ~26mm，其他镜头 = 其焦距/主摄焦距。UI 只显示测量出的 × 值，不编造名称。

### 3.4 滤镜

- 预览实时：`PreviewView.setRenderEffect(RenderEffect.createColorFilterEffect(ColorMatrixColorFilter))`（API 31+）。
- 拍摄烘焙：同一矩阵 `ColorMatrixColorFilter` 绘制到新位图重编码 JPEG（95），再重写 EXIF。所见即所得。

### 3.5 EXIF

- 用 `androidx.exifinterface:exifinterface` 读取/写入：Make/Model/LensModel/焦距/光圈/35mm 等效/Software/Orientation + UserComment（滤镜/镜头/数码变焦）。
- 保存到 `Pictures/Luma`（MediaStore，含 IS_PENDING 原子写入）。

## 4. 产品设计决策（合成）

1. 3 条横向胶囊条（模式/变焦/滤镜）取代隐藏手势 —— 更易操作。
2. 变焦档位：各镜头内在倍率 + 当前镜头 2/5/10/20×，上限 = intrinsic × maxDigitalZoom —— 真实且可预期。
3. 滤镜确定性色彩矩阵，无 AI 营销话术。
4. 全部本地处理，无网络上传；MediaStore 相册即见。

## 5. 参考文献

- https://store.google.com/us/magazine/pixel-camera-features?hl=en-US
- https://support.google.com/pixelcamera/answer/14106982?hl=en
- https://www.androidauthority.com/google-camera-3365224/
- https://developer.android.com/reference/androidx/camera/core/CameraSelector.Builder
- https://developer.android.com/media/camera/camerax (CameraX 概览)
- CameraX 1.5.3 sources：CameraSelector / AndroidRZoomImpl / CropRegionZoomImpl / Camera2PhysicalCameraInfoImpl / CameraInfo
