# 红果轻跳

安卓手机和平板上的自动上滑工具。支持 Android 7.0 及以上，适配红果短剧和红果免费漫剧。首次使用先授权无障碍服务，可选开启本地 VPN 过滤广告域名。

本地开发分支 `dev/ui-refresh` 基于 [lifeiyu-44/hongguo-ad-skipper 的 5da4412](https://github.com/lifeiyu-44/hongguo-ad-skipper/tree/5da441208ecbaaf07a8f23385c48f859cc9c4f48)。上游版本为 1.37.0。保留 `main` 跟踪 `upstream/main`，便于后续比较和合并。上游 README 标注仅供个人使用，仓库未附独立的 LICENSE 文件。

## 界面预览

<img src="docs/previews/home.png" width="220" alt="首页"> <img src="docs/previews/rules.png" width="220" alt="跳过规则"> <img src="docs/previews/tools.png" width="220" alt="工具">

[深色模式](docs/previews/night.png) · [横屏平板](docs/previews/tablet.png) · [窄屏手机](docs/previews/compact.png) · [桌面图标](docs/previews/launcher.png) · [插画说明](docs/artwork.md)

以上预览由 Robolectric 使用 Android 14 资源渲染。深色模式示例使用了模拟的服务状态和跳过次数。

## 安装和使用

1. 安装本地构建的 `dist/QingTiao-1.37.0-dev.1.apk`。应用 ID 为 `com.hongguo.qingtiao`，可与上游版同时安装，两者设置和统计相互独立。建议只启用一个版本的无障碍服务，避免重复上滑。
2. 在首页点「开启无障碍服务」，找到「红果轻跳 · 自动上滑」并开启。返回后检查首页右上角的状态。这个权限允许服务读取窗口信息和模拟手势，自动跳过仅针对两款红果应用。
3. 点「打开红果」开始播放。累计跳过次数按跳过动作统计，包括重试。在「规则」页调整跳过延迟和无倒计时广告的等待时间。遇到误翻页时可关闭画面型广告识别。
4. 可选的「拦截广告请求」使用本地 VPN 过滤设备的 DNS 查询，可能影响其他应用或与现有 VPN 冲突。可在「规则」页编辑名单、测试拦截。未命中的域名仍需向 DNS 服务器查询。

## 反馈与更新

默认独立版不会连接上游账号、自动更新或反馈服务器，反馈悬浮球默认关闭。可在「工具」中查看日志或主动生成反馈。反馈可能包含截图、界面文字、设备信息和日志。生成的文件保存在应用缓存内，确认后进入系统分享面板，由使用者选择接收方。取消描述页会丢弃这次待处理的反馈。

保留了自建服务构建选项。仅在自行部署兼容的 HTTPS 服务时向 Gradle 传入 `-PhongguoServer=https://example.com`，用实际服务地址替换示例值。该构建会启用账号、更新检查、应用安装权限及提交到指定服务的反馈。独立版打包脚本始终清空此选项。仓库内的 `cloud/` 和 `receiver/` 是上游配套程序，本地打包不需要启动它们。

## Windows 本地打包

运行 PowerShell，进入项目根目录，执行下面的脚本。

```powershell
.\scripts\build-local.ps1
```

脚本优先使用当前 Windows 用户目录下的 `AppData\Local\HongguoDev` 工具缓存。其他电脑需准备 JDK 17、Android SDK Platform 34、Build Tools 34.0.0，并设置 `JAVA_HOME` 和 `ANDROID_HOME`。无本地 Gradle 缓存时使用项目自带的 Gradle Wrapper。首次构建需联网解析依赖。

- 脚本运行界面测试、Lint、Release 构建、APK 签名与对齐检查。已签名的 APK 及 SHA-256 文件位于 `dist/`，测试渲染图位于 `app/build/previews/`。
- Windows 下项目路径含中文时，脚本将构建中间文件放在项目所在盘的 `tmp\QingTiao\outputs\app`。可通过 `-BuildDir` 指定同盘的独立英文目录。
- 首次签名会在 `%USERPROFILE%\AppData\Local\HongguoDev\signing` 创建专用的 `qingtiao.p12` 和受 Windows DPAPI 保护的 `qingtiao.dpapi`。后续覆盖安装需要同一签名，请妥善保留签名材料。更换系统或电脑前需在原 Windows 用户环境中安全备份可恢复的密钥及口令。切勿将它们提交到 Git。

## 其他系统

使用 JDK 17、Android SDK 34 和 Gradle Wrapper。下面的命令生成测试报告及未签名的 Release APK，安装前需使用自己的密钥签名。

```sh
./gradlew testDebugUnitTest lintDebug assembleRelease
```

无障碍授权、真实播放页上滑、截图授权和本地 VPN 需要在目标设备上验证。上游应用改版可能改变识别结果。
