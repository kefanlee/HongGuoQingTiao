<img src="docs/previews/launcher.png" width="94" alt="红果轻跳图标">

# 红果轻跳 · HongGuoQingTiao

[下载最新正式版](https://github.com/kefanlee/HongGuoQingTiao/releases/latest) · [版本记录](https://github.com/kefanlee/HongGuoQingTiao/releases) · [反馈问题](https://github.com/kefanlee/HongGuoQingTiao/issues)

由 [kefanlee](https://github.com/kefanlee) 维护的 Android 自动上滑工具，支持 Android 7.0 及以上的手机和平板。适配红果短剧和红果免费漫剧，提供快速跳过模式、跳过延迟设置、广告识别、可选的本地 DNS 过滤和应用内更新。

> **免责声明与防倒卖提示**：本项目永久开源免费，官方唯一发布仓库为 [https://github.com/kefanlee/HongGuoQingTiao](https://github.com/kefanlee/HongGuoQingTiao)。**如您是通过付费购买、加群收费或有偿代装获得本软件，请立即申请退款并直接举报售卖者！** 本项目**仅供个人技术学习与研究交流使用**，严禁用于任何商业用途或违法违规行为，请在下载学习后 24 小时内自行删除。本工具仅使用 Android 系统无障碍服务与本地 VPN DNS 过滤，不破解、不修改任何第三方客户端，使用风险与后果均由使用者自行承担。首次安装进入应用时需同意免责声明方可使用。

## 界面预览

<img src="docs/previews/home.png" width="200" alt="首页"> <img src="docs/previews/rules.png" width="200" alt="跳过规则"> <img src="docs/previews/tools.png" width="200" alt="工具"> <img src="docs/previews/night.png" width="200" alt="深色模式">

[深色模式](docs/previews/night.png) · [横屏平板](docs/previews/tablet.png) · [窄屏手机](docs/previews/compact.png) · [桌面图标](docs/previews/launcher.png) · [插画说明](docs/artwork.md)

以上预览由 Robolectric 使用 Android 14 资源渲染。深色模式示例使用了模拟的服务状态和跳过次数。

## 安装和使用

1. 打开[最新正式版](https://github.com/kefanlee/HongGuoQingTiao/releases/latest)，在 Assets 中下载以 `.apk` 结尾的文件。应用包名为 `com.kefanlee.hongguoqingtiao`，与早期本地测试版独立安装。建议只启用一个版本的无障碍服务，避免重复上滑。
2. 在首页点「开启无障碍服务」，找到「红果轻跳 · 自动上滑」并开启。返回后检查首页右上角的状态。这个权限允许服务读取窗口信息和模拟手势，自动跳过仅针对两款红果应用。
3. 点「打开红果」开始播放。累计跳过次数按跳过动作统计，包括重试。在「规则」页调整跳过延迟和无倒计时广告的等待时间。遇到误翻页时可关闭画面型广告识别。
4. 可选的「拦截广告请求」使用本地 VPN 过滤设备的 DNS 查询，内置字节/巨量引擎、穿山甲国内 SDK 与红果广告视频流精准规则（仅拦截 `*-reading-ad.qznovelvod.com`，不误伤 `*-reading-video.qznovelvod.com` 正片）。可在「规则 → 拦截名单」追加域名或用 `!域名` 设置白名单放行，也可点「测试拦截」验证。开启本地 VPN 可能影响其他应用或与现有 VPN 冲突。
5. 建议在红果短剧「我的 → 设置 → 关于红果 → 了解与管理广告推送」中关闭「程序化广告展示」和「个性化广告展示」，配合本工具体验更佳。

## 直播、试玩和横屏广告

在「规则」中开启「快速跳过模式」与「识别画面型广告」（均默认开启）。开启「快速跳过模式」时自动接管上方延迟滑块（滑块置灰不生效）：倒计时结束 `0 毫秒` 延迟立即上滑，无倒计时广告约 `80 毫秒` 确认 + `85 毫秒` 闪电上滑，倒计时最后 1 秒以 `40 毫秒` 频率复查。如需手动微调延迟，关闭「快速跳过模式」即可恢复上方滑块。

应用会检查无障碍控件中的播放器、底部箭头、横屏推广卡片和剧集控件。无文字提示时也能识别部分广告。仅凭空白页面不会上滑。识别过程不截图。遇到锁定倒计时会等待，遇到上滑未生效会重新检查当前画面，必要时换位置重试。系统读取控件的速度和红果的锁定时间会影响实际耗时。

## 下载更新

**v1.0.0 用户**请先打开「工具 → 检查更新」手动升级一次，或从[最新正式版](https://github.com/kefanlee/HongGuoQingTiao/releases/latest)下载 APK 覆盖安装。

从 v1.0.3 起，有新版本发布时应用会主动提醒，无需手动检查：

- **应用内自动提醒**：打开红果轻跳或回到前台时按需查询 GitHub 最新正式版（成功后 1 小时内不再重复查询），发现新版直接弹窗展示更新说明。
- **后台低频通知**：开启无障碍服务后，在联网使用红果期间最多每 12 小时检查一次，有新版时发送一条可关闭的通知（Android 13+ 需已授予通知权限），点击通知可直接进入更新确认。
- **随时关闭、不再提示**：更新弹窗和通知均提供 **「不再提示」** 按钮，也可在「工具 → 自动提醒新版本」中随时开关。关闭后不会再自动弹窗或发通知，但随时仍可通过「工具 → 检查更新」手动查询。
- 同一版本在 24 小时内最多自动提醒一次。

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

## 项目来源与社区借鉴

本项目基于 [lifeiyu-44/hongguo-ad-skipper 的 5da4412](https://github.com/lifeiyu-44/hongguo-ad-skipper/tree/5da441208ecbaaf07a8f23385c48f859cc9c4f48) 二次开发，保留原始提交记录。原仓库注明仅供个人使用，该提交未附独立的 LICENSE 文件。

### 融合与参考的社区方案

红果轻跳将多个开源社区的红果去广告/跳过实践融合到了原生免 Root 应用中，无需额外安装 GKD 或配置外部代理：

- **GKD 规则与控件快照**：参考了 [baidu0013/hongguo-short-drama-gkd](https://github.com/baidu0013/hongguo-short-drama-gkd/blob/main/gkd.json5)、[Lin-arm/GKD_subscription](https://github.com/Lin-arm/GKD_subscription/blob/main/src/apps/com.phoenix.read.ts) 及其[横屏卡片展开前后对比（Issue #215）](https://github.com/Lin-arm/GKD_subscription/issues/215)，融合了开屏/插屏关闭按钮识别、穿山甲控件 ID、直播与试玩画面特征以及横屏推广侧栏展开判定。
- **精细化红果/番茄 DNS 过滤**：参考了 [abclq/home-dns-adblock](https://github.com/abclq/home-dns-adblock) 的「主域放行 + 广告子域精准剥离」策略，在本地 VPN 过滤中精准拦截 `*-reading-ad.qznovelvod.com`（放行正片 `*-reading-video.qznovelvod.com`）、穿山甲国内 SDK 域名（`pangolin-sdk-toutiao.com`、`pglstatp-toutiao.com`、`pangolin.snssdk.com`）以及 `p*-ad-sign.byteimg.com` / `ads*-normal*.zijieapi.com` 动态子域，并支持 `!域名` 自定义白名单。
- **专用无障碍工具与社区实战**：参考了 [clarithromycine/ad-auto](https://github.com/clarithromycine/ad-auto) 等红果自动跳过项目及社区反馈，补全了常见跳过/关闭按钮文案、解锁上滑提示、直播/游戏试玩关键词，并在使用指南中整合了红果内置「关闭个性化/程序化广告推送」的配合建议。

### 回归验证

在 Robolectric 中回放了 14 份公开控件树快照（覆盖直播、试玩、横屏推广展开前后、锁定倒计时与普通剧集页），并补充了红果 DNS 精准拦截/正片放行、自定义白名单及更新「不再提示」的单元测试。测试验证了识别、域名匹配和状态机决策，实际手势翻页与本地 VPN 拦截效果仍需在真机上确认。
