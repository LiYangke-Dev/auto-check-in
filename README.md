<p align="center">
  <img src="docs/preview/logo.svg" width="88" alt="AutoCheckIn 应用图标">
</p>
<h1 align="center">AutoCheckIn</h1>
<p align="center"><strong>得力e+ 安卓自动打卡工具</strong><br>设好计划，手机到点自动亮屏、解锁并打卡，成功后可自动锁屏。</p>

<p align="center">
  <a href="https://github.com/LiYangke-Dev/auto-check-in/releases/latest"><img alt="最新版本" src="https://img.shields.io/github/v/release/LiYangke-Dev/auto-check-in.svg"></a>
  <a href="https://github.com/LiYangke-Dev/auto-check-in/releases"><img alt="累计下载量" src="https://img.shields.io/github/downloads/LiYangke-Dev/auto-check-in/total.svg"></a>
  <img alt="Android 9 及以上" src="https://img.shields.io/badge/Android-9%2B-23845a.svg">
  <a href="LICENSE"><img alt="非商业使用许可" src="https://img.shields.io/badge/license-Noncommercial-84613d.svg"></a>
</p>
<p align="center">
  <a href="https://afdian.com/a/LiYangke-Dev"><img src=".github/afdian.svg" alt="爱发电 · 支持开发者"></a>
</p>

## 下载安装

**[下载 APK · v1.2.0](https://github.com/LiYangke-Dev/auto-check-in/releases/download/v1.2.0/AutoCheckIn-v1.2.0.apk)** · [版本说明](https://github.com/LiYangke-Dev/auto-check-in/releases/tag/v1.2.0) · [历史版本](https://github.com/LiYangke-Dev/auto-check-in/releases)

适用于 Android 9 及以上。锁屏自动运行需要配置自动解锁和后台权限。仅限本人获授权且符合单位规定的场景。

## 核心功能

- **定时任务**　设置执行时段、重复日期、失败重试和响铃提醒。
- **自动执行**　通过内置地图选择目标位置，到点启动得力e+，等待定位和打卡按钮就绪。
- **锁屏运行**　支持自动亮屏、解锁，打卡成功后可返回桌面或熄屏锁屏。
- **试运行与记录**　亮屏或锁屏都能测试到提交前。可查看运行明细、日历和月报。

## 真机预览

<p align="center">
  <a href="docs/preview/tasks.png"><img src="docs/preview/tasks.png" width="32%" alt="任务首页"></a>
  <a href="docs/preview/records.png"><img src="docs/preview/records.png" width="32%" alt="运行记录"></a>
  <a href="docs/preview/settings.png"><img src="docs/preview/settings.png" width="32%" alt="设置"></a>
</p>
<p align="center">任务 · 记录 · 设置<br><sub>点击查看大图，个人配置和运行数据已隐藏。</sub></p>

## B 站视频

<table>
  <tr>
    <td width="50%" align="center" valign="top">
      <a href="https://www.bilibili.com/video/BV1JJURzZEEM/"><img src=".github/videos/tutorial.jpg" alt="在 B 站观看 AutoCheckIn 安卓设置教程" width="100%"><br><strong>安卓设置教程</strong></a><br>约 7 分钟
    </td>
    <td width="50%" align="center" valign="top">
      <a href="https://www.bilibili.com/video/BV13vURzmErW/"><img src=".github/videos/demo.jpg" alt="在 B 站观看 AutoCheckIn 手机实机演示" width="100%"><br><strong>手机实机演示</strong></a><br>28 秒
    </td>
  </tr>
</table>

## 快速开始

1. **登录得力e+**，确认本人账号，再打开 AutoCheckIn。
2. **完成引导**　进入「设置 → 使用帮助 → 新手引导」，按提示开启权限。到「设置 → 目标位置」选点保存，再点「设置 → 核验登录」。
3. **先试运行**　保持亮屏，点「任务 → 手动运行 → 试运行至打卡页 · 不提交」。结束后在「记录」页确认停在提交前。
4. **测试锁屏（可选）**　在「设置 → 解锁与亮屏」配置自动解锁，再点「任务 → 手动运行 → 锁屏试运行 · 不提交」。选好延时后立即锁屏。
5. **添加正式任务**　在「任务 → 添加任务」核对时间和重复日期后保存。需要自动锁屏时，选择「设置 → 签到成功后 → 熄屏锁屏」。

> **正式任务会尝试提交真实考勤。** 如果结果不明，请先到得力e+ 核对考勤记录，避免重复提交。

[完整使用手册](assets/manual.md) · [更新记录](CHANGELOG.md) · [反馈问题](https://github.com/LiYangke-Dev/auto-check-in/issues/new/choose)

## 常见问题

<details>
<summary>无障碍已开启，为什么仍显示未连接？</summary>

先返回任务页等待系统重新连接。若仍未恢复，在系统无障碍设置中关闭再开启 AutoCheckIn，返回确认显示「已连接」。

</details>

<details>
<summary>锁屏后任务没启动，先查什么？</summary>

打开「设置 → 后台健康检查」，检查自启动、电池限制和精确闹钟。重启手机后先手动解锁一次。选择手动解锁时仍需本人操作，建议先做锁屏试运行。

</details>

<details>
<summary>怎样升级并保留原有任务？</summary>

避开任务执行时段，在「设置 → 关于 AutoCheckIn → 检查更新」升级，或下载 APK 覆盖安装。不要卸载旧版，卸载会清空本地数据。升级前后请核对账号、计划和无障碍连接。

</details>

## 项目与开发

<details>
<summary>项目结构</summary>

| 目录与文件 | 用途 |
| --- | --- |
| [src/](src/) | 应用界面、定时任务、自动执行与锁屏处理 |
| [res/](res/) · [assets/](assets/) | 图标、界面资源、内置地图和离线手册 |
| [AndroidManifest.xml](AndroidManifest.xml) | 应用版本、权限和系统服务声明 |
| [test/](test/) · [test.ps1](test.ps1) | 测试用例与本地测试入口 |
| [build.ps1](build.ps1) · [GitHub Actions](.github/workflows/check.yml) | 构建 APK、验证签名和自动检查 |

</details>

<details>
<summary>开发与构建</summary>

[开发指南](AGENTS.md) · [当前进度](PROGRESS.md) · [测试报告](TEST-REPORT.md)

在 Windows 上准备 JDK 17 或 21、Android SDK Platform 35 和 Build Tools 35.0.0。将 JDK 的 bin 加入 PATH，设置 ANDROID_HOME 指向 SDK 根目录。项目使用 PowerShell 脚本，无需 Gradle。

在仓库根目录的 PowerShell 中依次运行以下命令。

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\test.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\build.ps1
```

规则测试只需要 JDK。构建时另用模拟页面运行签到流程回归，测试代码不会打进 APK。构建成功后生成 `out\AutoCheckIn-v1.2.0.apk`，并验证签名。脚本也支持通过 `-Sdk` 指定 SDK 根目录。本地工具布局见 [开发指南](AGENTS.md)。

默认使用本机调试签名。不同电脑生成的签名通常不同。

</details>

## 隐私与使用风险

配置和记录保存在本机。无障碍服务能读取屏幕并操作控件，自动解锁期间请妥善保管手机。模拟定位可能影响其他应用，手动开启后请及时关闭。地图和搜索会访问第三方服务。

反馈问题时请隐藏账号、解锁信息、位置和考勤记录。详见[隐私与风险](SECURITY.md)。

## 许可与作者

[非商业使用许可](LICENSE) · 允许个人免费使用和修改，禁止商用、倒卖和变相收费。欢迎分享项目链接，另行分发请遵守许可条款。

作者 **LiYangke-Dev**、**AAAsuperman**

第三方组件 [Leaflet](assets/leaflet-LICENSE.txt)、[Roboto Mono](assets/RobotoMono-OFL.txt) 沿用各自许可。底图来自高德，搜索通过 Photon 使用 OpenStreetMap 数据。

## 支持开发者

如果 AutoCheckIn 帮到了你，欢迎给项目点个 Star，或在 [爱发电](https://afdian.com/a/LiYangke-Dev) 请我们喝杯咖啡。赞助完全自愿，所有功能均可免费使用。
