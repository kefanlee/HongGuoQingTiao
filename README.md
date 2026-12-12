<img src="docs/previews/launcher.png" width="94" alt="红果轻跳图标">

# 红果轻跳 · HongGuoQingTiao

[下载最新正式版](https://github.com/kefanlee/HongGuoQingTiao/releases/latest) · [版本记录](https://github.com/kefanlee/HongGuoQingTiao/releases) · [反馈问题](https://github.com/kefanlee/HongGuoQingTiao/issues)

由 [kefanlee](https://github.com/kefanlee) 维护的 Android 自动上滑工具，支持 Android 7.0 及以上的手机和平板。适配红果短剧和红果免费漫剧，提供跳过延迟设置、广告识别、可选的本地 DNS 过滤和手动更新。

## 界面预览

<img src="docs/previews/home.png" width="220" alt="首页"> <img src="docs/previews/rules.png" width="220" alt="跳过规则"> <img src="docs/previews/tools.png" width="220" alt="工具">

[深色模式](docs/previews/night.png) · [横屏平板](docs/previews/tablet.png) · [窄屏手机](docs/previews/compact.png) · [桌面图标](docs/previews/launcher.png) · [插画说明](docs/artwork.md)

以上预览由 Robolectric 使用 Android 14 资源渲染。深色模式示例使用了模拟的服务状态和跳过次数。

## 安装和使用

1. 打开[最新正式版](https://github.com/kefanlee/HongGuoQingTiao/releases/latest)，在 Assets 中下载以 `.apk` 结尾的文件。应用包名为 `com.kefanlee.hongguoqingtiao`，与早期本地测试版独立安装。建议只启用一个版本的无障碍服务，避免重复上滑。
2. 在首页点「开启无障碍服务」，找到「红果轻跳 · 自动上滑」并开启。返回后检查首页右上角的状态。这个权限允许服务读取窗口信息和模拟手势，自动跳过仅针对两款红果应用。
3. 点「打开红果」开始播放。累计跳过次数按跳过动作统计，包括重试。在「规则」页调整跳过延迟和无倒计时广告的等待时间。遇到误翻页时可关闭画面型广告识别。
4. 可选的「拦截广告请求」使用本地 VPN 过滤设备的 DNS 查询，可能影响其他应用或与现有 VPN 冲突。可在「规则」页编辑名单、测试拦截。未命中的域名仍需向 DNS 服务器查询。

## 下载更新

在「工具」页点「检查更新」。发现新版本后，阅读更新说明并点「下载更新」。首次安装更新时，系统可能要求允许红果轻跳安装应用。返回后，在 Android 安装界面确认即可。也可以点「版本记录」用浏览器下载。

应用仅在你主动检查或下载时访问此仓库的 [GitHub Releases](https://github.com/kefanlee/HongGuoQingTiao/releases)。检查使用 [GitHub 最新正式版接口](https://docs.github.com/en/rest/releases/releases#get-the-latest-release)，忽略草稿和预发布版本。安装前检查文件大小、GitHub 提供的 SHA-256（如有）、包名、版本名称、版本码和签名。不会静默安装。

## 数据与反馈

广告识别在本机完成，无需注册。反馈悬浮球默认关闭。主动生成反馈时可能包含截图、屏幕文字、设备信息和运行日志。文件保存在应用缓存中，分享对象由你选择。取消描述页会丢弃本次待处理的反馈。请勿在公开 Issue 中粘贴含隐私的信息。

## Windows 本地打包

运行 PowerShell，进入项目根目录，执行下面的脚本。

```powershell
.\scripts\build-local.ps1
```

脚本优先使用当前 Windows 用户目录下的 `AppData\Local\HongguoDev` 工具缓存。其他电脑需准备 JDK 17、Android SDK Platform 34、Build Tools 34.0.0，并设置 `JAVA_HOME` 和 `ANDROID_HOME`。无本地 Gradle 缓存时使用项目自带的 Gradle Wrapper。首次构建需联网解析依赖。

- 脚本运行界面测试、Lint、Release 构建、APK 签名与对齐检查。已签名的 APK 及 SHA-256 文件位于 `dist/`，测试渲染图位于 `app/build/previews/`。
- Windows 下项目路径含中文时，脚本将构建中间文件放在项目所在盘的 `tmp\QingTiao\outputs\app`。可通过 `-BuildDir` 指定同盘的独立英文目录。
- 首次签名会在 `%USERPROFILE%\AppData\Local\HongguoDev\signing\HongGuoQingTiao` 创建专用的 `qingtiao.p12` 和受 Windows DPAPI 保护的 `qingtiao.dpapi`。后续覆盖安装需要同一签名，请妥善保留签名材料。更换系统或电脑前需在原 Windows 用户环境中安全备份可恢复的密钥及口令。切勿将它们提交到 Git。

## 维护者发布新版本

开发分支为 `dev/ui-refresh`，正式版从 `main` 发布。使用原发布电脑和原签名，通过 GitHub CLI 登录具有仓库写入权限的账号。

1. 在 `app/build.gradle.kts` 中同时递增 `versionName` 和 `versionCode`。例如，首版为 `1.0.0` 和 `1`，下一版可以使用 `1.0.1` 和 `2`。
2. 新建对应的 UTF-8 版本说明，如 `docs/releases/v1.0.1.md`。提交改动，将发布提交推送到 GitHub 的 `main`，保持工作区干净。
3. 在项目根目录使用 PowerShell 7 运行发布脚本。

```powershell
.\scripts\publish-release.ps1
```

脚本在本机测试和签名，检查发布证书，将 APK 和 SHA-256 文件上传为草稿，核对 GitHub 返回的文件摘要后再发布为 Latest。只推送代码不会触发应用更新。若上传中断，请先检查仓库中的草稿，避免重复发布。

手动发布时，使用 `v主版本.次版本.修订号` 格式的标签，上传同一签名的 `HongGuoQingTiao-版本号.apk` 和对应 `.sha256` 文件，发布为最新正式版。发布证书 SHA-256 为 `293b7c977f26b0d34c4e35e0bbf4b7f50562d472ed9959f73b78572034282335`。

## 其他系统

使用 JDK 17、Android SDK 34 和 Gradle Wrapper。下面的命令生成测试报告及未签名的 Release APK，安装前需使用自己的密钥签名。

```sh
./gradlew testDebugUnitTest lintDebug assembleRelease
```

无障碍授权、真实播放页上滑、截图授权和本地 VPN 需要在目标设备上验证。上游应用改版可能改变识别结果。

## 项目来源

本项目基于 [lifeiyu-44/hongguo-ad-skipper 的 5da4412](https://github.com/lifeiyu-44/hongguo-ad-skipper/tree/5da441208ecbaaf07a8f23385c48f859cc9c4f48) 二次开发，保留原始提交记录。原仓库注明仅供个人使用，该提交未附独立的 LICENSE 文件。
