# Luma Camera — 完整方案

> 生成时间：2026-12-25 · 目标：美观扁平、类谷歌相机、更易操作的 Android 原生相机 App

## 1. 产品定位

- 学习谷歌相机：竖向模式切换、无级变焦、场景化拍摄、零层级设置。
- 更易操作：3 个横向胶囊条（模式 / 变焦 / 滤镜）替代隐藏手势，所见即所得。
- 差异化：12 款实时预览并可烘焙进 JPEG 的滤镜；EXIF 全字段详情；镜头锁定 + 数码裁切。

## 2. 核心技术方案（对照 CameraX 1.5.3 源码验证）

| 需求 | 方案 | 依据 |
|---|---|---|
| 镜头锁定 | `CameraSelector.Builder().setPhysicalCameraId(cameraId)` | CameraSelector.java 官方注释 |
| 变焦→数码裁切 | 锁定后 `setZoomRatio` 只改 crop/zoom-ratio，无镜头切换 | CropRegionZoomImpl / AndroidRZoomImpl |
| 变焦档位 | 焦距比算内在变焦；UI 只显示真实 × 值，不编造镜头名 | 用户要求 |
| 实时滤镜 | Compose ColorFilter 预览 + 同矩阵烘焙 JPEG | 同一矩阵 |
| EXIF | ExifInterface 补写 14+ 字段到 Pictures/Luma | 保留 HAL EXIF |
| 算法优化 | ZSL、JPEG95、后台烘焙、低光 Boost、3 档曝光策略 | 公开 API |

## 3. 页面设计

- 取景页：全屏黑色沉浸；顶部缩略图/闪光/翻转/设置；底部三胶囊条 + 快门。
- EXIF 详情页：照片 + 全字段表格。
- 图库页：竖排大图。
- 主题：墨黑 + 奶油白 + 珊瑚橙，扁平无阴影。

## 4. 工程结构

```
app/src/main/java/io/github/hzr12/luma/
├─ core/     model · filter · exif · media
├─ camera/   CameraSession · LensScanner
└─ ui/       theme · capture · exif · gallery · MainActivity
docs/research/   市场调研 + CameraX 验证
.github/workflows/  ci.yml · release.yml
```

## 5. CI/CD

- ci.yml：testDebugUnitTest → assembleDebug → artifact。
- release.yml：v* tag → 仓库 Secrets 签名 → GitHub Release。

## 6. 验收标准（demo）

1. assembleDebug 出 APK；2. 单测（ZoomPlanner/FilterPresets/EXIF）；3. 滤镜实时预览；4. 拍摄含 EXIF；5. 镜头锁定+数码裁切；6. CI 工作流；7. 调研文档。

## 7. 风险与决策

- 无真机：Roborazzi 截图测试 + 尽量模拟器实测。
- 特效管线（SurfaceProcessor）需 GL：demo 走预览 ColorFilter + 拍摄烘焙双路径。
- Release 签名密钥放仓库 Secrets；无密钥时用 debug 签名并注明。

