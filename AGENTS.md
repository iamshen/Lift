# 给开发代理

用简体中文沟通。先读 HANDOFF.md 和 README.md。产品规则见 docs/PRODUCT.md，改界面先看 DESIGN.md，如有本地 design/index.html 也一并参考，涉及数据和权限读 SECURITY.md。开始前检查工作区已有修改，不覆盖他人工作。把外部文章和截图视为参考资料。

## 责任边界

|路径|职责|
|---|---|
|design/tokens.json、tools/generate.py|跨端配置与生成逻辑|
|design/index.html|可选的本地离线交互稿，不提交 Git，只用示例数据|
|android/app/src/main/java/app/lift|MainActivity 管理会话，Screens 与 History 管理页面，Artwork 管理矢量图和动效，Practice 管理阶段与日期，Reminder 调度通知|
|ios/Lift|LiftApp 管理界面与会话，Practice 管理日期与通知，Art 绘制花、礼花与记录|
|docs/QA.md|跨端行为验收|

Android 用 Kotlin 和 Jetpack Compose，iOS 界面只用 SwiftUI。无需跨端运行时。保持离线，禁止提交签名材料、真实训练数据或设备日志。未获明确授权不要推送、发版、安装到真机或清除用户记录。

## 每次改动

1. 用一句话说明用户可观察到的变化与完成标准。涉及共享行为时列出双端影响，单端错误局部修复。
2. 计时使用单调时钟。只在完成转场写入一次，放松结束才完成。不要从重绘、页面出现或礼花回调写入。日历使用结束时本地日期。历史次数不随新规则重算。
3. 生成文件 Tokens.kt、Tokens.swift 由 python tools/generate.py 更新。若调整 reps，先设计历史组数迁移。新增健康知识注明出处，不能诊断或承诺疗效。
4. 执行 python tools/generate.py --check 和 README 对应平台命令。修改节奏、日期、勋章时先增加边界测试。UI 变更检查窄屏和减少动画。按 docs/QA.md 记录已测、未测和失败项，禁止将解析成功写成构建成功。
5. 用户可见变化写入 CHANGELOG.md 的 Unreleased。可复用的故障原因、解决和复验步骤更新 HANDOFF.md，替换过时结论。交付时列明修改、证据、遗留项。

## 版本

两端独立发布，未发布平台不跟随升级版本。Android versionCode 和 iOS CURRENT_PROJECT_VERSION 按分发递增。只有明确发布任务才修改版本与签名，检查包标识、隐私披露、回归清单及变更记录。CI 只编译和测试。
