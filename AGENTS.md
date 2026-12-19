# AutoCheckIn 开发指南

## 开始工作

1. 以当前仓库根目录为工作区。先读 [交接](HANDOFF.md)、[进度](PROGRESS.md) 和 [验证范围](TEST-REPORT.md)，再检查相关源码与 `git status --short`。不要改动同级归档工程或引入旧应用数据。
2. 仅在需要真机时执行 `adb devices -l`，核对目标、前台、锁屏、无障碍和待执行任务。多设备时显式指定目标。不要把设备标识写入仓库。
3. 先说明验证计划。需求不清时一次只问一个关键问题。保留用户未提交的修改。

## 产品边界

- 只支持内置定位到得力e+ 的固定流程。不要添加通用应用启动器、第三方定位工具、账号、广告或统计。
- 保留任务、记录、设置三页，支持浅色、深色、跟随系统。设置按用途分组，避免重复入口，保留圆角对话框。高级设置暂留空。
- 目标位置通过内置地图选取。结束、失败和取消时均须清理模拟定位。不要改为常驻服务。
- 保持包名、签名连续性、任务和手机配置。变更 SharedPreferences 键或存储结构时补兼容测试。
- 用户文档写操作步骤，不列机型清单。用户本人设置系统权限。未经确认不安装、升级、更改后台设置或强行停止应用。

## 从哪里读代码

| 范围 | 入口和约束 |
| --- | --- |
| 界面 | `src/Main.java`、`DeviceSetup.java`、`Manual.java`。离线文档由 `assets/manual.md` 的二级标题生成目录 |
| 计划 | `Timer.java` 分发运行，`Plan.java` 计算日期，`Retry.java` 和 `RetryPlan.java` 管理重试 |
| 执行 | `Flow.runTask` 控制互斥和清理。核对 `Preflight`、`Access`、`Monitor` 和 `StopProgress` |
| 识别 | `Controls.java` 限定可见窗口和控件，`ControlRule.java`、`SafetyRule.java` 管理纯规则 |
| 仅观察 | `Observation.java` 和 `ObservationRule.java`，只检查状态，禁止触发页面操作 |
| 定位 | `MapPicker.java`、`assets/map.html`、`MapGeo.java`、`MockLocation.java`。地图与保存、注入坐标系之间的转换须有回归测试 |
| 锁屏 | `UnlockSettings.java`、`UnlockRule.java`、`Vault.java`、`DisplayWake.java`。未确认控件不得盲划或反复尝试 |
| 诊断 | `Diagnosis.java` 使用白名单，`Report.java` 在本机生成。不得记录凭据、位置、搜索词或考勤内容，不导出设备信息、应用清单、账号、任务名或原始日志 |

## 执行与验证

- 默认用只读观察或明确标有“不提交”的模式。仅测试定位为 mode 11，连贯试运行为 mode 6，正式提交为 mode 0。不要用倒计时做调试。正式操作每次单独确认设备、账号和时间。提交结果不明时只核对，不重复发起。
- 运行和解锁期间禁止 `uiautomator dump`。空闲时也避免连续抓取。检查后重新确认无障碍已连接。不要将原始截图、系统日志或凭据放进源码。
- Windows PowerShell 先运行 `test.ps1` 再运行 `build.ps1`，完整命令见 [README](README.md)。优先使用本地 `tools/android-15`、`tools/android-35/android.jar`，否则使用标准 SDK。工具和输出不入库。
- 纯规则放在无 Android 依赖的类中，更新 `test.ps1` 的编译清单。测试入口位于 `test/*.java`，平台替身在 `test/platform`。构建阶段生成 AppVersion，不手改生成文件。
- 1.2.0 正式版的 versionCode 为 45。后续升级包须使用更高的 versionCode。
- 发布版本只在 `AndroidManifest.xml` 更新 versionName 和递增 versionCode。维护 CHANGELOG、PROGRESS 和 TEST-REPORT。HANDOFF 只保留当前交接要点，不追加设备流水。
- 区分 JVM 测试、APK 构建、安装、控件识别、真机执行与实际业务结果。没有证据时明确标记未验证。未经授权不上传、发布或推送。
