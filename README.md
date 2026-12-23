# Hexygon（氦气）

个人自用版知乎第三方客户端，基于 `huajiqaq`（Hydrogen 开发者）重构期的 Zhihu++ 修改而来——Hydrogen（氢，1 号元素）加上知乎++（`++`）便是 **Hexygon（氦气）**。

> **自用与协作说明**：本项目仅为个人自用分支，遵循 GNU AGPL-3.0-only 按现状（AS IS）公开对应源码。
> - **保留 Issue 与 PR**：不关闭反馈入口，但本项目**默认不承诺积极维护或及时响应**；若提议或改动与个人使用习惯、审美或方向冲突（或本人不喜欢），可能会直接关闭或自行删改。
> - **接受 AI 辅助贡献**：欢迎使用 AI 辅助编写代码或提交 PR，但提交者**至少需要清楚自己在说什么、改了什么、为什么这么改**并能对改动负责，拒绝连提交者自己都不理解的盲目堆砌。如需按自己的方向修改，也欢迎直接 Fork。

## 基线与自用改动

- **上游基线**：[`4b4e9f5dcc73bf9c03a6d52f251099fc4c279857`](https://github.com/zly2006/zhihu-plus-plus/commit/4b4e9f5dcc73bf9c03a6d52f251099fc4c279857)（`2026-12-14 23:22:53 +0800`，作者 `huajiqaq`，提交：`refactor: 拆出 shared-updater 并合并 buildSrc，修复弹窗预测返回、分栏搜索、403 提示与桌面瘦身`），保留 18 模块 KMP 架构与 Material 3 Expressive / Miuix HyperOS 4 双皮肤界面。
- **本分支补充改动**：
  - Android 平板 / 多窗口 / 屏幕旋转 / 深浅色切换防 Activity 重建稳定修复；
  - 外接蓝牙键鼠快捷键、列表鼠标下拉刷新与预测返回误触隔离；
  - 阅读页右侧 `0dp` 贴边吸附「▲ 上一答 / ▼ 下一答」双按钮胶囊；
  - Android `SettingsStore` 缓存、阅读页防每像素重组、长图文去 `BoxWithConstraints`、双层 `LayerBackdrop` 去重与 R8 Full-Mode 优化；
  - 默认关闭上游遥测，并将 `shared-updater` 更新源切换至本仓库，避免误触发上游旧版覆盖。

## 基线对应界面

以下为基线 `4b4e9f5` 仓库自带的 Material 3 Expressive / Miuix 重构界面截图：

| 首页 | 文章阅读 |
| :---: | :---: |
| ![首页截图](fastlane/metadata/android/zh-CN/images/phoneScreenshots/1_home.jpg) | ![文章截图](fastlane/metadata/android/zh-CN/images/phoneScreenshots/5_article.jpg) |

## 构建说明

```bash
./gradlew :app:assembleLiteRelease # R8 优化包
./gradlew :app:assembleLiteDebug
```

## 开源许可与上游致谢

本项目以 [GNU AGPLv3](LICENSE)（`AGPL-3.0-only`）开源，保留原项目 `zly2006/zhihu-plus-plus` 及 `huajiqaq` 重构提交的原始版权与许可声明；根据 AGPLv3 第 5 条说明，本仓库源码已在上述基线提交之上进行了修改并按现状公开。
