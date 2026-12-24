# Lift 开发交接

## 构建

- 使用 JDK 17，安装 SDK Platform 36 和 Build Tools 37.0.0。只读 SDK 无法自动补装缺失版本。先检查 java -version 与 gradlew --version，再运行 README 中的任务。
- 仓库根目录用 Python 3.10+ 运行 python tools/generate.py --check。改动设计配置或 SVG 后先运行 python tools/generate.py，提交生成的 Tokens.kt 和 Tokens.swift。design/index.html 仅本地保留，生成脚本只更新已有交互稿。修改脚本后，在本地和不含交互稿的 git archive 中分别运行 --check，确认 CI 不依赖本地文件。
- Android 通过 importArtwork 将 design/svg 转为 VectorDrawable。升级 Android Gradle Plugin 后复核旋转、描边、锁定贴纸与自适应图标。Windows 使用 gradlew.bat。

## 发布

- 在仓库外设置 LIFT_KEYSTORE（绝对路径）和 LIFT_STORE_PASSWORD（仅当前构建进程），PKCS12 别名为 lift。正式更新沿用首次发布证书，增加 versionCode。禁止把密码或签名文件提交到仓库。
- 在 android 目录执行 ./gradlew --no-daemon :app:assembleRelease :app:testDebugUnitTest :app:lintRelease :app:lintDebug。用 apksigner verify --verbose --print-certs 核对签名。发布后从公开链接重新下载并对照 SHA-256。
- 调试包与正式包签名不同。使用独立模拟器验收，避免卸载已有应用或清除数据。

## 行为约束

计时用单调时间，完整结束时按本地日期写入一次。Android 每组固定 6 次。旧记录没有 seconds 时按每次 8 秒折算，不能乘当前节奏。完成时同一次编辑写入累计秒数和每日次数，清除记录同步移除 seconds。切换节奏后复核历史时长不变。修改组长前先考虑历史组数兼容。切后台暂停，Activity 重建会丢失未完成组。

Android 为运动桃界面。真机通知、读屏和大字号仍需专项验收。

iOS 0.1.0 在 Native checks 的 ios 任务中构建并启动模拟器。下载 iphone-preview 检查引导、首页、训练、完成截图和 practice.mp4。冷启动可能超过 5 分钟，simctl 截图可能延迟 10 秒，不能用固定等待推断阶段。CI_CAPTURE 构建仅在模拟器带 -capturePractice 启动时等待录屏信号，随后自动开始。回看视频确认首页、6 次提起与放松、完成页。实际点击由独立 interactions 任务验证，范围见 docs/QA.md。

GitHub 托管运行器可能未将 sdkmanager 放入 PATH。先用 setup-android 安装指定平台及 Build Tools，再运行 Gradle，检查 Actions 的安装、编译、测试和 Lint 步骤。

## 表情过渡

桃子底图自带五官，半透明叠加表情会露出底图，出现两套眼睛。训练中用不透明底色遮住原五官，在同一坐标系内插值绘制。录屏逐帧检查第 3、8 秒后 400 毫秒，确认只有一套五官，暂停和关闭动画时保留原表情。

## 阶段震动验收

模拟器不能判断实际手感。用 adb 指定模拟器，比较 dumpsys vibrator_manager 中 app.lift.practice 的 TOUCH 请求。开始、放松各新增一次，同阶段暂停再继续不新增。关闭阶段震动并重启后重复。系统触感开关与动画时长缩放相互独立，验收后恢复原值。

## 底栏

Compose 的点击范围受修饰符顺序影响。底栏用 selectable 包住上下内边距，避免外层 Row 留下不可点的空白。调整后检查三页选中态，并在 320 dp 宽、150% 字号下复核文字是否截断。

## Android 更新
CNB 发布 API 请求需带 Accept: application/vnd.cnb.api+json，否则发行版列表会返回 406。轮换凭据后用发布脚本的 cnb_request 只读查询 /user/whoami，核对 resource.path 和 repo-release:rw，再查询 /iamshen/Lift/-/releases，空列表也表示读取成功。
CNB 的 API latest 在匿名请求下返回 401。客户端用公开仓库的 /-/releases/latest/download/update.json 和 /-/releases/download/v版本/Lift-v版本.apk，重定向仅允许 cnb.cool 和 asset.cnb.cool。发布后匿名下载并与 GitHub 同批文件逐字节比对。

1.2.0 原版只连 GitHub，国内直连失败时可用 CNB 正式 APK 覆盖，无需卸载。1.2.1 起支持双源。验证首个双源版本时区分原版与保留旧版本号的双源测试包。
v1.1.0（versionCode 3）及以前没有 update.json，首个支持自更新的正式包仍需手动安装。后续用 tools/release_android.py 同时发布三个附件，保持 update.json 固定名称，APK 按版本标签定位。更换证书前需先设计兼容迁移，客户端和脚本均校验证书。调试包不能覆盖正式包，模拟器链路验证使用独立包名、同一调试证书和递增版本，测试附件只在临时副本中替换网络输入。

正式更新验收用只读模拟器和临时源码副本，仅降低 versionName 和 versionCode，沿用正式签名，不发布测试包。直连 GitHub 超时时，可在启动模拟器时通过 -http-proxy 指定主机已有代理，发布进程设置 HTTPS_PROXY。安装后用 pm path 定位 base.apk，核对 SHA-256 与公开附件一致，再复查记录和版本提示。

## iOS 运动桃复验

模拟器重启后记录页已显示 12 次，直接读 Library/Preferences 的 plist 仍可能读到旧次数。只在 CI_CAPTURE 模拟器中由重启后的记录页输出汇总，核对日志 Reloaded count and duration 的 6 48 与 12 60。

- 旧 days 只存次数，按每次 8 秒迁移。首次完成后以单个 records 保存每日次数和累计秒数。Swift 测试命令见 README。CI 从全新模拟器开始，标准组后检查 6 次、48 秒，退出未完成组再完成 1/1 后检查 12 次、60 秒。不要在有用户数据的设备运行录制脚本。
- 含 Spacer 的多段记录页会累加 VStack 间距。查看 history.png 和 combined.png，确保七天日期在底栏上方。compact.png 使用 320 点内容宽度和强制静态动效，不能替代系统设置和真机验证。
- Artwork.xcassets 的 SVG 由生成器同步。AppIcon 单独从 peach.svg 放在 300 × 300 黄色画布、下移 35 单位，渲染为 1024 × 1024 无透明通道 PNG。


## XCUITest

Windows 脚本读写 Lift.xcconfig 时显式指定 UTF-8。默认编码可能把中文名称写成乱码但仍能编译。CI 的 Verify Lift identity 检查生成的 Info.plist，名称应为「轻提」，包标识应为 app.lift.practice。

- 在全新、无个人数据的 GitHub macOS 运行器上执行 tools/test_ios.sh。LiftInteractions 用独立包标识 app.lift.interactions 和 app.lift.declined，分别允许、拒绝系统通知，避免权限相互干扰。正式标识仍为 app.lift.practice。
- 主流程 6 个用例按编号共享模拟数据（先完整一组，再加四组，最后清空），不可乱序或并行。拒绝授权单独执行。新增用例时同步脚本内的通过数检查，避免测试未被发现却显示成功。下载 iphone-interactions 中的两段 MP4 和 JSON 报告，后台等待 60 秒时显示模拟器桌面属预期。
