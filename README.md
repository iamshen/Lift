<p align="center">
  <img src="design/svg/peach.svg" width="130" alt="运动桃">
</p>
<h1 align="center">轻提 Lift</h1>
<p align="center">今天，你提了么？</p>

<p align="center">
  <a href="https://github.com/iamshen/Lift/releases/latest"><img alt="最新版本" src="https://img.shields.io/github/v/release/iamshen/Lift?label=Android&amp;color=168458"></a>
  <a href="https://github.com/iamshen/Lift/releases"><img alt="累计下载" src="https://img.shields.io/github/downloads/iamshen/Lift/total?label=downloads&amp;color=7561BB"></a>
  <a href="LICENSE"><img alt="代码许可 MIT" src="https://img.shields.io/badge/code-MIT-FFE878"></a>
</p>

<p align="center"><a href="https://github.com/iamshen/Lift/releases/latest"><strong>下载 Android 正式版</strong></a> · <a href="https://cnb.cool/iamshen/Lift/-/releases">国内下载（CNB）</a> · Android 8.0 及以上</p>

<p align="center">
  <img src="docs/images/home.png" width="31%" alt="练习页，底栏选中实心桃子图标">
  <img src="docs/images/history.png" width="31%" alt="近 13 周练习记录，底栏选中实心日历图标">
  <img src="docs/images/book.png" width="31%" alt="勋章贴纸册，底栏选中实心奖章图标">
</p>

## 跟着运动桃练一组

- **练习**　默认轻提 3 秒，放松 5 秒，6 次共 48 秒。可在设置中切换节奏、自定义秒数或关闭阶段震动。
- **提醒**　自选时间，锁屏只写「留一分钟给自己」。
- **记录**　近 13 周格子和 7 天柱状图，点开查看每天的次数。
- **勋章**　累计解锁 8 张贴纸，休息几天也不会清零。
- **隐私**　免注册，练习和记录可离线使用，记录保存在本机。
- **Android 更新**　设置中可手动检查。1.2.0 及以前若无法获取更新，可从国内下载页手动覆盖安装一次，无需卸载。1.2.1 起启动时优先连接 CNB，检查或下载失败时切换到 GitHub，每 24 小时最多自动检查一次，可关闭。确认下载后按系统提示允许安装并确认更新。跳过的版本仍可手动检查。

<details>
<summary>看跟练和礼花动效（节选）</summary>
<p align="center"><img src="docs/images/practice.gif" width="260" alt="运动桃随节奏起落，完成后播放礼花"></p>
</details>

节奏仅供参考。练习时保持自然呼吸，如感到疼痛请停止并咨询专业人员。

## 本地构建

使用 JDK 17、Android SDK 36 和 Build Tools 37.0.0。克隆完整仓库后执行

```sh
cd android
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

Windows 使用 `gradlew.bat`。iOS 仍在开发中，暂无安装包。在 Mac 上用 Xcode 16.4 打开 ios/Lift.xcodeproj，选择 iPhone 模拟器运行。也可从仓库根目录执行以下检查。

```sh
python3 tools/generate.py --check
cd ios
swiftc Lift/Tokens.swift Lift/Practice.swift PracticeTests.swift -o /tmp/lift-tests && /tmp/lift-tests
xcodebuild -project Lift.xcodeproj -scheme Lift -configuration Debug -destination 'generic/platform=iOS Simulator' build
```

GitHub Actions 的 Native checks 另行生成模拟器截图和录屏，下载 iphone-preview 查看，保留 7 天。实际点击、滚轮、后台恢复与系统通知授权由 interactions 任务测试，下载 iphone-interactions 查看原始录屏和测试摘要。

## Android 发布

沿用正式签名，在 android/app/build.gradle 递增 versionCode，使用三段数字 versionName，将 Unreleased 变更移入同名的 `## 1.2.0 · Android` 章节（版本号按实际替换，每条以 `- ` 开头）。设置 ANDROID_HOME、LIFT_KEYSTORE 和 LIFT_STORE_PASSWORD，签名文件留在仓库外。

- `python tools/release_android.py` 执行生成检查、正式构建、单测及双构建类型 Lint，在 android/build/releases/v版本号 下生成 APK、校验文件及 update.json。默认不上传。
- `python tools/release_android.py --inspect 路径.apk` 仅从现有正式包生成附件，不编译、不发布。
- 双源配置写入根目录 `cnb-repo.txt`，仅填写公开仓库路径（组织/仓库），留空仅使用 GitHub。CNB 需初始化 main 分支。CNB 访问令牌指定此仓库，仅授予 `repo-release:rw`。Windows 可安装 pywin32，在当前用户的 Windows 凭据管理器中添加普通凭据，地址为 `Lift/CNB/iamshen/Lift`，用户名为 `cnb`，密码为令牌。轮换时更新同一条凭据。发布进程若指定 `LIFT_CNB_TOKEN` 则优先使用该值。令牌不写入仓库或 APK。脚本先准备 CNB 草稿，再发布 GitHub 和 CNB，逐一匿名校验各源文件。若仅一端完成，先核对两边草稿和最新版本，使用同一批附件补齐，避免旧清单持续提示已是最新版。
- 获得发布授权后，确认 Git 工作区干净，提交及对应 v版本号 标签已推到 iamshen/Lift，gh 已登录并安装 curl。执行 `python tools/release_android.py --publish` 重新构建，核对标签与版本递增，创建草稿并将其发布为 Latest，再从公开链接下载比对三份附件。中途失败先检查 GitHub 草稿或已发布状态，核验失败不会自动撤回。

## 授权

代码使用 [MIT 许可](LICENSE)。运动桃、勋章和原创插画[保留版权](ASSETS.md)。[Lucide 图标许可](design/svg/LICENSE-lucide.txt)。
