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

<p align="center"><a href="https://github.com/iamshen/Lift/releases/latest"><strong>下载 Android 正式版</strong></a> · Android 8.0 及以上</p>

<p align="center">
  <img src="docs/images/home.png" width="31%" alt="练习页，底栏选中实心桃子图标">
  <img src="docs/images/history.png" width="31%" alt="近 13 周练习记录，底栏选中实心日历图标">
  <img src="docs/images/book.png" width="31%" alt="勋章贴纸册，底栏选中实心奖章图标">
</p>

## 跟着运动桃练一组

- **练习**　默认轻提 3 秒，放松 5 秒，6 次共 48 秒。Android 可在设置中切换节奏或自定义。
- **提醒**　自选时间，锁屏只写「留一分钟给自己」。
- **记录**　近 13 周格子和 7 天柱状图，点开查看每天的次数。
- **勋章**　累计解锁 8 张贴纸，休息几天也不会清零。
- **隐私**　免注册，离线使用，记录保存在本机。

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

Windows 使用 `gradlew.bat`。iOS 源码仍在开发中，暂无安装包。

## 授权

代码使用 [MIT 许可](LICENSE)。运动桃、勋章和原创插画[保留版权](ASSETS.md)。[Lucide 图标许可](design/svg/LICENSE-lucide.txt)。
