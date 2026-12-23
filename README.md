# AutoCheckIn

**AutoCheckIn 是一款用于得力e+ 的安卓自动打卡工具。** 设好时间和重复日期后，手机可以按计划亮屏、解锁、打开得力e+ 并打卡。支持在打卡成功后自动锁屏，运行结果可在「记录」页查看。

**[下载 Android 安装包（v1.2.0）](https://github.com/LiYangke-Dev/auto-check-in/releases/download/v1.2.0/AutoCheckIn-v1.2.0.apk)** · 适用 Android 9 及以上 · [发布说明与校验值](https://github.com/LiYangke-Dev/auto-check-in/releases/tag/v1.2.0)

## 视频教程

- **[安卓设置教程](https://www.bilibili.com/video/BV1JJURzZEEM/)**（B 站 · 约 7 分钟）从安装、权限设置到锁屏试运行和定时计划。
- **[手机实机演示](https://www.bilibili.com/video/BV13vURzmErW/)**（B 站 · 28 秒）快速了解 AutoCheckIn 在手机上如何运行。

## 第一次怎么用

1. **登录得力e+。** 确认当前账号是你本人要使用的账号，再打开 AutoCheckIn。
2. **按引导设置。** 进入「设置 → 使用帮助 → 新手引导」，按提示开启无障碍、定位和后台权限。在「设置 → 目标位置」选点保存，再点「设置 → 核验登录」。
3. **先试一次，不提交。** 保持亮屏，点「任务 → 手动运行 → 试运行至打卡页 · 不提交」。结束后打开「记录」，确认流程停在提交前。
4. **需要锁屏运行时**，在「设置 → 解锁与亮屏」配置自动解锁，再选「任务 → 手动运行 → 锁屏试运行 · 不提交」，选择延时后锁屏。选择手动解锁时仍需本人操作。
5. **设置定时打卡。** 打开「任务 → 添加任务」，核对账号、时间和重复日期后保存。需要打卡后自动锁屏，可在「设置 → 签到成功后」选择「熄屏锁屏」。

> **正式任务会尝试提交真实考勤。** 仅限本人获授权且符合单位规定的场景。结果不明时，先核对得力e+ 的考勤记录，避免重复提交。

应用通过无障碍服务读取和操作页面，模拟定位可能影响其他应用。系统省电策略和锁屏方式也会影响运行。遇到问题可先查看「设置 → 后台健康检查」。

[完整使用手册](assets/manual.md) · [隐私与风险](SECURITY.md) · [更新记录](CHANGELOG.md)

<details>
<summary>已有用户如何升级</summary>

先核对当前账号和已有计划，避开任务执行时段。进入「设置 → 关于 AutoCheckIn → 检查更新」，或下载上方 APK 覆盖安装。不要卸载旧版，卸载会清空本地数据。升级后请核对任务和无障碍连接。

</details>

<details>
<summary>开发、构建与反馈</summary>

[开发指南](AGENTS.md) · [当前进度](PROGRESS.md) · [测试报告](TEST-REPORT.md)

在 Windows 上准备 JDK 17 或 21、Android SDK Platform 35 和 Build Tools 35.0.0。将 JDK 的 bin 加入 PATH，设置 ANDROID_HOME 指向 SDK 根目录。项目使用 PowerShell 脚本，无需 Gradle。

在仓库根目录的 PowerShell 中依次运行以下命令。

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\test.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\build.ps1
```

规则测试只需要 JDK。构建时另用模拟页面运行签到流程回归，测试代码不会打进 APK。构建成功后生成 `out\AutoCheckIn-v1.2.0.apk`，并验证签名。脚本也支持通过 `-Sdk` 指定 SDK 根目录。本地工具布局见 [开发指南](AGENTS.md)。

默认使用本机调试签名。不同电脑生成的签名通常不同。

反馈时请提供应用版本、复现步骤和实际现象。请勿公开账号、解锁信息、位置、考勤内容或原始日志。

</details>

## 许可与作者

[非商业使用许可](LICENSE) · 允许个人免费使用和修改，禁止商用、倒卖和变相收费。欢迎分享项目链接，另行分发请遵守许可条款。

作者 **LiYangke-Dev**、**AAAsuperman** · [爱发电支持开发者](https://afdian.com/a/LiYangke-Dev)

第三方组件 [Leaflet](assets/leaflet-LICENSE.txt)、[Roboto Mono](assets/RobotoMono-OFL.txt) 沿用各自许可。底图来自高德，搜索通过 Photon 使用 OpenStreetMap 数据。
