import SwiftUI

@main
struct LiftApp: App {
    var body: some Scene {
        WindowGroup { PracticeView().preferredColorScheme(.light) }
    }
}

private enum Screen { case home, exercise, finished, history, reminder }

private struct PracticeView: View {
    @Environment(\.scenePhase) private var scene
    @AppStorage("read") private var readGuide = false
    @AppStorage("time") private var time = ""
    @State private var log = UserDefaults.standard.dictionary(forKey: "days") as? [String:Int] ?? [:]
    @State private var screen = Screen.home
    @State private var today = Date()
    @State private var elapsed = 0.0
    @State private var running = false
    @State private var guide = false
    @State private var clear = false
    @State private var choice = Date()
    @State private var saving = false
    @State private var error = ""
    private var total: Int { log.values.reduce(0,+) }

    private func startPractice() {
        screen = .exercise
        running = true
    }

    private func home() {
        running = false
        elapsed = 0
        today = Date()
        screen = .home
    }

    private func action(_ label: String, perform: @escaping () -> Void) -> some View {
        Button(action: perform) {
            Text(label).bold().foregroundStyle(.white)
                .frame(maxWidth: .infinity, minHeight: CGFloat(buttonHeight))
                .background(blue, in: Capsule())
        }
    }

    var body: some View {
        ScrollView {
            VStack(spacing: 24) {
                switch screen {
                case .home:
                    HStack {
                        Text("轻提").font(.largeTitle.bold())
                        Spacer()
                        Button("每日提醒") { screen = .reminder }
                    }
                    Text("今天已完成 \(log[dayKey(today),default:0]/reps) 组")
                    Flower(number: duration)
                    Text("轻柔练习 · \(reps) 次").font(.title2.bold())
                    Text("轻提 \(hold) 秒　放松 \(rest) 秒").foregroundStyle(quiet)
                    Button("练习方法") { guide = true }
                    action("开始练习", perform: startPractice)
                    Button("记录与勋章") { screen = .history }
                case .exercise: exercise
                case .finished:
                    Text("这一组，完成了").font(.title.bold())
                    Flower(number: duration).overlay { Confetti() }
                    Text("\(reps) 次轻提 · \(duration) 秒")
                    if let i = limits.lastIndex(where: { $0 <= total && $0 > total-reps }) {
                        Text("解锁 · " + names[i]).font(.title2.bold())
                    }
                    Text(tips[max(0,total/reps-1)%tips.count])
                    action("查看记录") { screen = .history }
                    Button("返回首页", action: home)
                case .history:
                    Text("练习记录").font(.title.bold())
                    Text("累计 \(total) 次 · \(log.count) 天")
                    History(log: log,today: today)
                    action("返回首页",perform: home)
                    Button("清除记录",role: .destructive) { clear = true }
                case .reminder: Group { reminder }.disabled(saving)
                }
            }.padding(24).frame(maxWidth: 480).frame(maxWidth: .infinity).id(screen)
        }
        .background(paper.ignoresSafeArea()).foregroundStyle(ink).tint(blue)
        .onAppear { guide = !readGuide }
        #if CI_CAPTURE && targetEnvironment(simulator)
        .task {
            guard ProcessInfo.processInfo.arguments.contains("-capturePractice") else { return }
            let signal = URL.documentsDirectory.appending(path: "start-practice")
            while !FileManager.default.fileExists(atPath: signal.path) {
                do { try await Task.sleep(for: .milliseconds(250)) } catch { return }
            }
            do { try await Task.sleep(for: .seconds(3)) } catch { return }
            if screen == .home && !guide { startPractice() }
        }
        #endif
        .alert("第一次练习",isPresented: $guide) {
            Button("知道了") { readGuide = true }
        } message: {
            Text("像忍住排气一样轻轻向内上方提起，再完全放松。自然呼吸，不要夹臀。节奏仅作示例，疼痛时请停止并咨询专业人员。")
        }
        .alert("清除全部记录和勋章？",isPresented: $clear) {
            Button("确认清除",role: .destructive) {
                log = [:]
                UserDefaults.standard.removeObject(forKey: "days")
            }
            Button("取消",role: .cancel) {}
        } message: { Text("清除后无法恢复，提醒时间保留。") }
        .onChange(of: scene) { _, phase in
            if phase != .active { running = false } else { today = Date() }
        }
        .task(id: running) {
            guard running else { return }
            let origin = ContinuousClock.now
            let previous = elapsed
            while running && !Task.isCancelled {
                let delta = origin.duration(to: .now).components
                elapsed = previous + Double(delta.seconds) + Double(delta.attoseconds)/1e18
                if elapsed >= Double(duration) {
                    running = false
                    today = Date()
                    log[dayKey(today), default: 0] += reps
                    UserDefaults.standard.set(log, forKey: "days")
                    elapsed = 0
                    screen = .finished
                    return
                }
                do { try await Task.sleep(for: .milliseconds(32)) } catch { return }
            }
        }
    }

    @ViewBuilder private var exercise: some View {
        let p = Phase(second: Int(elapsed))
        let t = elapsed.truncatingRemainder(dividingBy: Double(hold + rest))
        let progress = p.lifting ? t/Double(hold) : 1 - (t-Double(hold))/Double(rest)
        Text("第 \(p.round) / \(reps) 次").font(.title.bold())
        Flower(number: p.left, scale: CGFloat(1 - 0.27*progress))
        Text(running ? (p.lifting ? "轻轻提起" : "完全放松") : "已暂停 · 请放松").font(.title.bold())
        Text("自然呼吸，不要憋气")
        action(running ? "暂停" : "继续") { running.toggle() }
        Button("结束且不记录",action: home)
    }

    @ViewBuilder private var reminder: some View {
        Text("每日提醒").font(.title.bold())
        Text("留一分钟给自己")
        Text(time.isEmpty ? "已关闭" : "每天 " + time)
        DatePicker("提醒时间", selection: $choice, displayedComponents: .hourAndMinute)
        action("保存提醒") {
            saving = true
            Task { @MainActor in
                defer { saving = false }
                do {
                    if try await Daily.schedule(choice) {
                        time = choice.formatted(date: .omitted, time: .shortened)
                        error = ""
                    } else { error = "请在系统设置中允许通知" }
                } catch { self.error = "设置失败，请稍后重试" }
            }
        }
        Text(error)
        Button("关闭提醒") { Daily.cancel(); time = ""; error = "" }
        Button("返回首页",action: home)
    }
}
