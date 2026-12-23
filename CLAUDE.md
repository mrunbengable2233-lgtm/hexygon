# Hexygon（氦气）协作与治理规则

## 项目定位与唯一主远端

- **项目定位**：`Hexygon（氦气）` 是 `mrunbengable2233-lgtm` 基于 `4b4e9f5` 重构基线维护的个人自用知乎客户端（Kotlin Multiplatform：以 Android 为主，含桌面与 Web 共享代码），开源协议为 `AGPL-3.0-only`。
- **唯一主远端**：唯一允许写入的远端为 `origin`（`mrunbengable2233-lgtm/hexygon`）。**严禁**向任何上游仓库（如 `zly2006/zhihu-plus-plus`）推送、提 PR、评论或发起任何写操作（保持 `upstream` push 为 `DISABLED`）。

## 最高铁律：零云端计费、零自动审计、人工合并与防封号限速

- **绝对禁止任何 GitHub Actions 与自动化工作流**：
  - 严禁新增、恢复或触发 `.github/workflows/`、Dependabot、Webhook、GitHub Pages 自动部署或任何云端 CI/CD。
  - 一切编译、格式化、静态检查与测试仅限本地按需执行，避免消耗 GitHub Pro 免费配额或触发 10 倍 macOS / 2 倍 Windows 计费倍率与存储上限。
- **绝对禁止任何 Agent 自动审计、自动评论或自动操作 Issue / PR**：
  - 严禁 Agent 自动回复 Issue/PR、自动打标签、自动关单、自动 Review、自动修改订阅或自动 Merge。
  - **所有 PR 与代码合并一律由仓库所有者本人手动审阅与处理**。
- **严格控制提交、推送与 GitHub API 速度（防反滥用封号红线）**：
  - **本地合并验证后再低频推送**：严禁“改几行推一次”、严禁高频 `git push` / `git push --force`、严禁短时间内连续创建或编辑大量 PR、分支、Release 或评论；单次任务在本地完整验证通过后，合并为少量干净提交并**最多推送 1 次**。
  - **严禁循环轮询与批量 API 抓取**：禁止 `gh api --paginate` 全量扫库、禁止循环轮询远端状态、禁止使用个人账号 Token 执行任何批量写操作，防止触发 GitHub Secondary Rate Limit 与自动化滥用风控封号。
- **禁止触碰其他配额与计费陷阱**：
  - 禁止启用或引导使用 GitHub Codespaces、Git LFS、GitHub Packages、自托管/高配 Runner 或 Copilot 自动 PR Review。
  - 大体积安装包仅在本地构建，如需分发仅由本人手动上传至免费的 GitHub Release 附件。

## 极简开发与本地验证约定

- **改动与提交流程**：只改已确认的需求或缺陷，保留工作树既有修改；未获本次任务明确指示，不执行 `git commit` 或 `git push`。
- **关键代码与环境边界**：
  - 知乎入站 JSON 模型使用 `camelCase`，由 `ZhihuJson.decodeJson()` 自动转换 `snake_case`，不手工改键或用入站 `@SerialName` 绕过。
  - 保留自有 `.kt` / `.kts` 文件的 AGPLv3 版权头以及全部第三方署名与许可声明。
  - 严禁反编译或解压 `.gradle/caches` 下的 `.jar` / `.aar`。
  - 未经明确授权不操作物理设备，不执行 `./gradlew --stop`。
- **本地常用命令**（统一带 `--max-workers=2`）：
  ```bash
  ./gradlew ktlintFormat ktlintCheck --max-workers=2
  ./gradlew :shared-core:jvmTest :shared-domain:jvmTest :shared-feature-settings:jvmTest :shared-updater:jvmTest --max-workers=2
  ./gradlew :app:assembleLiteRelease --max-workers=2   # R8 Full-Mode 本地自用包
  ```
