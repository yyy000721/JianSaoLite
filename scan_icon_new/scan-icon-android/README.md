# 扫码 App 图标 · 安卓资源包

## 接入方式

把 `res/` 下的文件按相同路径复制进 app 模块的 `res/`，Manifest 中引用：

```xml
android:icon="@mipmap/ic_launcher"
android:roundIcon="@mipmap/ic_launcher_round"
```

## 内容说明

| 文件 | 作用 |
|---|---|
| `res/mipmap-anydpi-v26/ic_launcher.xml` | 自适应图标（方形遮罩入口） |
| `res/mipmap-anydpi-v26/ic_launcher_round.xml` | 自适应图标（圆形遮罩入口） |
| `res/drawable/ic_launcher_foreground.xml` | 前景矢量层：扫码四角 + 扫描线 |
| `res/drawable/ic_launcher_monochrome.xml` | 主题色层：Android 13+ Material You 按壁纸动态上色 |
| `res/values/ic_launcher_background.xml` | 背景层纯色 `#EDEEF1` |
| `svg/scan-icon.svg` | 矢量源文件（含五边形底），用于 Play 商店 512 图标导出等 |
| `preview/icon_512.png` | 512×512 PNG 预览 |

## 说明

- API 26+ 桌面图标全部由矢量层渲染，无需各密度 PNG；`minSdk < 26` 时需自行给 `mipmap-*dpi` 补 legacy 位图（可用 `preview/icon_512.png` 缩放生成）。
- adaptive icon 的背景层会被系统圆形/圆角遮罩裁切，因此背景为纯色；完整的五边形造型保留在 `svg/scan-icon.svg`，适合商店页、引导页等不受遮罩的场景。
- 改主题色无需改代码：系统取色作用于 `monochrome` 层；要改图标底色只改 `ic_launcher_background`。
