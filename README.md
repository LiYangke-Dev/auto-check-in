# AutoCheckIn

[![爱发电 · 支持开发者](.github/afdian.svg)](https://afdian.com/a/LiYangke-Dev)

Android 上的得力e+ 考勤辅助工具。用内置地图选择位置，设置执行计划，通过无障碍服务观察页面并执行操作。支持亮屏、锁屏试运行和本地运行记录。

**1.1.5** · Android 9 及以上 · 原生 Java · 简体中文

**[下载 AutoCheckIn-v1.1.5.apk](https://github.com/LiYangke-Dev/auto-check-in/releases/download/v1.1.5/AutoCheckIn-v1.1.5.apk)** · [发布说明与校验值](https://github.com/LiYangke-Dev/auto-check-in/releases/tag/v1.1.5)

[使用文档](assets/manual.md) · [隐私与风险](SECURITY.md) · [开发指南](AGENTS.md) · [更新记录](CHANGELOG.md)

## 当前版本

1.1.5 为定时任务增加一次备用检查，安排在计划时间后 30 秒。无障碍服务重新连接时也会核对计划。到达截止时间后不再补执行，已发出提交请求的同一轮任务只核对结果。

图案解锁时，应用最多等待 5 秒，连续两次确认首页后才上滑一次。可在「设置 → 设备与流程测试 → 亮屏与解锁」单独检测图案锁屏页。

每次新任务都可能再次打卡，提交结果不明时请先核对记录。沿用 1.0.0 的本机调试签名。验证范围见[测试报告](TEST-REPORT.md)。

已有安装的用户请先核对签名，避开任务执行时段再覆盖升级。升级会重新检查计划，仍在执行时段内的到期任务可能启动。请勿为解决签名冲突而卸载原应用，卸载会清空本地数据。

## 开始使用

1. 安装应用，阅读隐私说明。登录得力e+，确认当前账号。
2. 打开 **设置 → 新手引导**，按提示核对权限、定位和解锁方式。权限由本人在系统中开启。
3. 先在亮屏状态测试，结束后到 **记录** 查看结果。需要测试锁屏时，再选择锁屏试运行。

| 想验证什么 | 入口 | 行为 |
| --- | --- | --- |
| 仅启用虚拟定位 | 任务 → 虚拟定位 | 手动开关，不计时，不打开得力e+ |
| 观察工作台按钮 | 设置 → 定位 → 仅测试定位 | 观察约 30 秒，不点击页面 |
| 验证页面识别 | 任务 → 手动运行 → 试运行至打卡页 | 可以导航页面，停在提交前 |
| 验证亮屏与解锁 | 任务 → 手动运行 → 锁屏试运行 | 延时启动，要求设备已锁定，不提交 |
| 验证闹钟触发 | 新手引导 → 定时自检 | 仅自检闹钟 |

**立即运行、倒计时和正式任务可能产生真实考勤记录。** 仅在本人获授权的设备和场景中使用，遵守单位规定。若结果不明，先核对得力e+ 记录，避免重复操作。

## 数据和权限

- 应用没有独立账号、广告或统计上报。配置和记录保存在本机，诊断报告可在「记录」页预览并手动复制。
- 无障碍服务能够读取屏幕和操作控件。自动解锁会暴露屏幕内容，请妥善保管设备。
- 地图和搜索会访问第三方服务。模拟定位可能影响其他应用。任务临时开启的定位会在结束时清理，手动开启的定位请用完后关闭。详见 [隐私与风险](SECURITY.md)。
- 系统省电、重启、锁屏方式和得力e+ 页面更新都可能影响运行。最低安装版本不代表所有设备均已验证。

## 从源码构建

在 Windows 上准备 JDK 17 或 21、Android SDK Platform 35 和 Build Tools 35.0.0。将 JDK 的 bin 加入 PATH，设置 ANDROID_HOME 指向 SDK 根目录。项目使用 PowerShell 脚本，无需 Gradle。

在仓库根目录的 PowerShell 中依次运行以下命令。

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\test.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\build.ps1
```

规则测试只需要 JDK。构建时另用模拟页面运行签到流程回归，测试代码不会打进 APK。构建成功后生成 `out\AutoCheckIn-v1.1.5.apk`，并验证签名。脚本也支持通过 `-Sdk` 指定 SDK 根目录。本地工具布局见 [开发指南](AGENTS.md)。

默认使用本机调试签名。不同电脑生成的签名通常不同。

## 仓库结构

| 路径 | 内容 |
| --- | --- |
| [src](src) | 应用界面、计划调度、执行流程与设备适配 |
| [assets](assets) 和 [res](res) | 内置地图、离线文档和 Android 资源 |
| [test](test) | JVM 规则测试与 Android 平台替身 |
| [test.ps1](test.ps1) 和 [build.ps1](build.ps1) | 本地测试、构建与验签 |
| [GitHub Actions](.github/workflows/check.yml) | Windows 自动测试与构建工作流 |

## 开发与反馈

- [代码结构与协作约定](AGENTS.md) · [当前状态](PROGRESS.md) · [测试与验收](TEST-REPORT.md)
- 反馈时提供应用版本、复现步骤、预期结果和实际现象。请勿公开账号、解锁信息、位置、考勤内容或原始日志。

## 作者与第三方组件

软件作者：**LiYangke-Dev** **AAAsuperman**

地图界面使用 [Leaflet](assets/leaflet-LICENSE.txt)，底图来自高德，搜索通过 Photon 使用 OpenStreetMap 数据。项目自身尚未指定开源许可证。公开分发前需确认第三方服务条款、素材授权及发布签名。

## 支持开发者

如果 AutoCheckIn 帮到了你，欢迎给项目点个 Star，或在 [爱发电](https://afdian.com/a/LiYangke-Dev) 请我们喝杯咖啡。赞助完全自愿，所有功能均可免费使用。
