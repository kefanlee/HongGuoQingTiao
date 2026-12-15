<img src="docs/previews/launcher.png" width="94" alt="红果轻跳图标">

# 红果轻跳 · HongGuoQingTiao

[下载最新正式版](https://github.com/kefanlee/HongGuoQingTiao/releases/latest) · [版本记录](https://github.com/kefanlee/HongGuoQingTiao/releases) · [反馈问题](https://github.com/kefanlee/HongGuoQingTiao/issues)

由 [kefanlee](https://github.com/kefanlee) 维护的 Android 自动上滑工具，支持 Android 7.0 及以上的手机和平板。适配红果短剧和红果免费漫剧，提供跳过延迟设置、广告识别、可选的本地 DNS 过滤和应用内更新。

## 界面预览

<img src="docs/previews/home.png" width="220" alt="首页"> <img src="docs/previews/rules.png" width="220" alt="跳过规则"> <img src="docs/previews/tools.png" width="220" alt="工具">

[深色模式](docs/previews/night.png) · [横屏平板](docs/previews/tablet.png) · [窄屏手机](docs/previews/compact.png) · [桌面图标](docs/previews/launcher.png) · [插画说明](docs/artwork.md)

以上预览由 Robolectric 使用 Android 14 资源渲染。深色模式示例使用了模拟的服务状态和跳过次数。

## 安装和使用

1. 打开[最新正式版](https://github.com/kefanlee/HongGuoQingTiao/releases/latest)，在 Assets 中下载以 `.apk` 结尾的文件。应用包名为 `com.kefanlee.hongguoqingtiao`，与早期本地测试版独立安装。建议只启用一个版本的无障碍服务，避免重复上滑。
2. 在首页点「开启无障碍服务」，找到「红果轻跳 · 自动上滑」并开启。返回后检查首页右上角的状态。这个权限允许服务读取窗口信息和模拟手势，自动跳过仅针对两款红果应用。
3. 点「打开红果」开始播放。累计跳过次数按跳过动作统计，包括重试。在「规则」页调整跳过延迟和无倒计时广告的等待时间。遇到误翻页时可关闭画面型广告识别。
4. 可选的「拦截广告请求」使用本地 VPN 过滤设备的 DNS 查询，可能影响其他应用或与现有 VPN 冲突。可在「规则」页编辑名单、测试拦截。未命中的域名仍需向 DNS 服务器查询。

## 直播、试玩和横屏广告

在「规则」中开启「识别画面型广告」（默认开启）。建议将「无倒计时广告等待」设为 0.5 秒，「倒计时结束后延迟」设为 50 毫秒。v1.0.2 默认使用这组值，升级时会保留手动调整过的选项。

应用会检查无障碍控件中的播放器、底部箭头、横屏推广卡片和剧集控件。无文字提示时也能识别部分广告。仅凭空白页面不会上滑。识别过程不截图。遇到锁定倒计时会等待，遇到上滑未生效会重新检查当前画面，必要时换位置重试。系统读取控件的速度和红果的锁定时间会影响实际耗时。

## 下载更新

**v1.0.0 用户**请先打开「工具 → 检查更新」手动升级一次，或从[最新正式版](https://github.com/kefanlee/HongGuoQingTiao/releases/latest)下载 APK 覆盖安装。

从 v1.0.1 起，每次打开红果轻跳或回到前台时，应用会按需查询 GitHub 上的最新正式版。成功检查后 1 小时内不再自动查询。同一个版本在 24 小时内最多自动提醒一次。应用关闭时不发送后台通知。随时可以通过「工具 → 检查更新」手动查询，不受上述间隔限制。

看到新版提示后，查看更新说明并点「下载更新」。下载可取消。首次安装更新时，系统可能要求允许红果轻跳安装应用。返回后，在 Android 安装界面确认即可。也可点「版本记录」用浏览器下载。

检查版本会访问 [GitHub 最新正式版接口](https://docs.github.com/en/rest/releases/releases#get-the-latest-release)，不附带反馈内容或账号信息。仅在确认下载后获取 APK，安装前检查大小、GitHub 提供的 SHA-256（如有）、包名、版本名称、版本码和签名。不会静默安装。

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

## 维护者一键发布正式版

在原签名电脑上用 GitHub CLI 登录 kefanlee，保留本地签名材料。完成代码修改后，确认开发分支 `dev/ui-refresh` 中的项目变更都可以公开，然后双击根目录的 **一键发布正式版.cmd**。窗口显示绿色的「已正式发布」和 APK 链接即为成功。

1. 脚本读取 GitHub 最新正式版，默认递增末位版本号和内部版本码，例如 `v1.0.1 → v1.0.2`。如果已经手动填了更高的版本号，则使用该版本号。没有新改动时重复双击不会产生新版本。
2. 推荐在 `docs/releases/v版本号.md` 提前写好 UTF-8 版本说明，用户能在更新弹窗中看到。没有说明文件时会生成一条简短的安装提示。
3. 脚本先测试、打包并检查签名，再提交项目变更，同步推送到 `main` 和 `dev/ui-refresh`，最后上传 APK 及校验文件到 GitHub 草稿，核对摘要后发布为 Latest。
4. 远程有未合入的提交、版本冲突或已有同名草稿时会停止。若上传中断，请先检查 GitHub Releases 中的草稿。请勿更换签名密钥。

在 PowerShell 中执行 `.\scripts\publish-release.ps1 -Preview` 可预览版本和变更文件，不会提交或发布。发布证书 SHA-256 为 `293b7c977f26b0d34c4e35e0bbf4b7f50562d472ed9959f73b78572034282335`。

## 其他系统

使用 JDK 17、Android SDK 34 和 Gradle Wrapper。下面的命令生成测试报告及未签名的 Release APK，安装前需使用自己的密钥签名。

```sh
./gradlew testDebugUnitTest lintDebug assembleRelease
```

无障碍授权、真实播放页上滑、截图授权和本地 VPN 需要在目标设备上验证。上游应用改版可能改变识别结果。

## 项目来源

本项目基于 [lifeiyu-44/hongguo-ad-skipper 的 5da4412](https://github.com/lifeiyu-44/hongguo-ad-skipper/tree/5da441208ecbaaf07a8f23385c48f859cc9c4f48) 二次开发，保留原始提交记录。原仓库注明仅供个人使用，该提交未附独立的 LICENSE 文件。

### 识别规则参考与回归验证

参考了 [baidu0013 的开屏和直播规则](https://github.com/baidu0013/hongguo-short-drama-gkd/blob/main/gkd.json5)、[Lin-arm 的红果规则及公开快照](https://github.com/Lin-arm/GKD_subscription/blob/main/src/apps/com.phoenix.read.ts) 和[横屏卡片展开前后的对比](https://github.com/Lin-arm/GKD_subscription/issues/215)。识别逻辑在应用内运行，无需安装 GKD。

v1.0.2 在 Robolectric 中回放了 14 份公开控件树快照。直播、试玩和两份已展开的横屏推广样本在模拟时间 0.5 秒时首次触发上滑。另有一份明确可上滑的样本即时触发。两份锁定样本和七份普通页面样本在 6 秒回放中均未触发。测试验证了识别和动作决策，实际手势能否翻页还需在手机上确认。
