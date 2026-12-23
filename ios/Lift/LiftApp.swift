import SwiftUI

@main
struct LiftApp: App {
    var body: some Scene {
        WindowGroup {
            PracticeView()
                #if CI_CAPTURE && targetEnvironment(simulator)
                .frame(width: ProcessInfo.processInfo.arguments.contains("-compact") ? 320 : nil)
                #endif
                .preferredColorScheme(.light).environment(\.locale, Locale(identifier:"zh_CN"))
        }
    }
}

func primary(_ title: String, icon: String? = nil, action: @escaping () -> Void) -> some View {
    Button(action:action) {
        HStack {
            if let icon { glyph(icon) }
            Text(title).font(.headline)
        }.frame(maxWidth:.infinity,minHeight:58).foregroundStyle(.white)
            .background(ink,in:RoundedRectangle(cornerRadius:19))
    }
}

private enum Screen: Int {
    case home, history, book, settings, exercise, finished
    var color: Color {
        switch self {
        case .home,.exercise: butter
        case .finished: mint
        case .book: lilac
        default: paper
        }
    }
}

private struct PracticeView: View {
    @Environment(\.scenePhase) private var scene
    @AppStorage("read") private var readGuide = false
    @AppStorage("vibration") private var vibration = true
    @AppStorage("lift") private var liftSeconds = hold
    @AppStorage("relax") private var relaxSeconds = rest
    @State private var screen = Screen.home
    @State private var records = Records.load()
    @State private var today = Date()
    @State private var running = false
    @State private var elapsed = 0.0
    @State private var guide = false
    @State private var clear = false
    @State private var cue = -1
    @State private var feedback = 0
    private var rhythm: Rhythm { Rhythm(lift:liftSeconds,relax:relaxSeconds) }

    private func home() {
        running = false
        elapsed = 0
        screen = .home
        today = Date()
    }

    private func startPractice() {
        elapsed = 0
        cue = -1
        screen = .exercise
        running = true
    }

    @MainActor private func tick() async {
        guard running else { return }
        let origin = ContinuousClock.now
        let previous = elapsed
        while running && !Task.isCancelled {
            let delta = origin.duration(to:.now).components
            elapsed = previous + Double(delta.seconds) + Double(delta.attoseconds)/1e18
            guard let phase = rhythm.phase(Int(elapsed)) else {
                running = false
                today = Date()
                records.finish(dayKey(today),rhythm:rhythm)
                records.save()
                screen = .finished
                return
            }
            if phase.stage != cue {
                cue = phase.stage
                if vibration { feedback += 1 }
            }
            do { try await Task.sleep(for:.milliseconds(32)) } catch { return }
        }
    }

    private var tabs: some View {
        HStack(spacing:0) {
            ForEach(0..<3) { i in
                let current = screen.rawValue == i
                let name = ["nav-practice","nav-history","nav-medal"][i]
                Button {
                    today = Date()
                    screen = [Screen.home,.history,.book][i]
                } label: {
                    VStack(spacing:3) {
                        glyph(name + (current ? "-filled" : ""),24).frame(height:32)
                        Text(["练习","记录","勋章"][i]).font(.caption).fontWeight(current ? .bold : .regular)
                    }.padding(.vertical,8).frame(maxWidth:.infinity).contentShape(Rectangle())
                        .foregroundStyle(current ? ink : ink.opacity(0.65))
                }.accessibilityIdentifier("tab-\(i)").accessibilityAddTraits(current ? .isSelected : [])
            }
        }.background(paper)
    }

    private func stat(_ icon: String, _ text: String) -> some View {
        VStack(spacing:5) {
            glyph(icon,19)
            Text(text).font(.subheadline.bold())
        }.frame(maxWidth:.infinity)
    }

    private func welcome(_ height: CGFloat) -> some View {
        let count = records.days[dayKey(today)] ?? 0
        return VStack(spacing:12) {
            HStack {
                Text("轻提 LIFT!").font(.system(size:25,weight:.black)).italic()
                Spacer()
                Button { screen = .settings } label: {
                    glyph("settings",24).frame(width:46,height:46).background(.white.opacity(0.5),in:Circle())
                }.accessibilityLabel("设置")
            }
            Spacer(minLength:0)
            VStack(spacing:7) {
                Text(count == 0 ? "今天提了么？" : "今天，提过啦！").font(.largeTitle.weight(.black))
                Text("\(shortDay(today))　·　今日已完成 \(count/reps) 组").font(.subheadline)
            }
            Spacer(minLength:0)
            Stage().frame(height:height)
            Spacer(minLength:0)
            HStack(spacing:0) {
                stat("timer","\(rhythm.duration) 秒")
                Divider().frame(height:42)
                stat("repeat-2","\(reps) 次")
                Divider().frame(height:42)
                stat("wind","提 \(rhythm.lift) 松 \(rhythm.relax)")
            }
            Spacer(minLength:0)
            VStack(spacing:0) {
                primary("开始练习",icon:"play",action:startPractice)
                Button { guide = true } label: {
                    HStack(spacing:4) { glyph("circle-question-mark",16); Text("第一次怎么练？") }
                        .font(.subheadline).frame(minHeight:44)
                }
            }
        }
    }

    private func training(_ height: CGFloat) -> some View {
        let phase = rhythm.phase(Int(elapsed)) ?? Phase(round:reps,lifting:false,left:1)
        return VStack(spacing:12) {
            HStack {
                Button { if running { running = false } else { home() } } label: {
                    glyph("arrow-left").frame(width:44,height:44)
                }.accessibilityLabel(running ? "暂停" : "结束且不记录")
                Spacer()
                Text("第 \(phase.round) / \(reps) 次").bold()
            }
            HStack {
                ForEach(0..<reps,id:\.self) { i in
                    Capsule().fill(ink.opacity(i < phase.round ? 1 : 0.15)).frame(height:7)
                }
            }
            Spacer(minLength:0)
            Text(!running ? "已暂停，请放松" : phase.lifting ? "轻轻提起" : "完全放松").font(.title.bold())
            HStack(alignment:.firstTextBaseline) {
                Text("\(phase.left)").font(.system(size:64,weight:.black,design:.rounded))
                Text("秒")
            }.accessibilityElement(children:.combine).accessibilityIdentifier("countdown")
            Spacer(minLength:4)
            Stage(rhythm:rhythm,elapsed:elapsed,running:running).frame(height:height)
            Text("自然呼吸，不要憋气")
            Spacer(minLength:0)
            primary(running ? "暂停" : "继续",icon:running ? "pause" : "play") { running.toggle() }
                .accessibilityIdentifier("pause-resume")
            Button("结束且不记录",action:home).frame(minHeight:44).accessibilityIdentifier("discard")
        }
    }

    private func finished(_ height: CGFloat) -> some View {
        let total = records.total
        return VStack(spacing:16) {
            Spacer(minLength:0)
            Text("提得漂亮！").font(.largeTitle.weight(.black))
            Text("\(reps) 次轻提 · \(rhythm.duration) 秒")
            Spacer(minLength:0)
            Stage().frame(height:height)
            if unlocked(total) > unlocked(total-reps) {
                Text("新勋章 · " + names[unlocked(total)-1]).font(.title3.bold())
            }
            Text(tips[max(0,total/reps-1)%tips.count])
            Spacer(minLength:0)
            primary("完成",action:home)
            Button("查看记录") { screen = .history }.frame(minHeight:44)
        }
    }

    @ViewBuilder private func page(_ height: CGFloat) -> some View {
        let stage = max(150,min(288,height*0.34))
        switch screen {
        case .home: welcome(stage)
        case .exercise: training(stage)
        case .finished: finished(stage)
        case .history: History(records:records,today:today) { clear = true }
        case .book: Book(total:records.total,height:height)
        case .settings:
            Settings(rhythm:Binding(get:{ rhythm },set:{ liftSeconds = $0.lift; relaxSeconds = $0.relax }),
                     vibration:$vibration,back:home)
        }
    }

    var body: some View {
        VStack(spacing:0) {
            GeometryReader { proxy in
                ScrollView {
                    page(proxy.size.height)
                        .frame(maxWidth:480,minHeight:proxy.size.height-32,alignment:.top)
                        .padding(.vertical,16).padding(.horizontal,20).frame(maxWidth:.infinity)
                }.id(screen).scrollBounceBehavior(.basedOnSize)
            }
            if screen.rawValue < 3 { tabs }
        }
        .background {
            screen.color.ignoresSafeArea()
            if screen == .home {
                RadialGradient(colors:[.white.opacity(0.42),.clear],center:.center,startRadius:0,endRadius:300)
            }
        }
        .overlay { if screen == .finished { Confetti() } }
        .foregroundStyle(ink).tint(ink).buttonStyle(.plain)
        .sensoryFeedback(.impact(weight:.light),trigger:feedback)
        .onAppear { guide = !readGuide }
        .alert("第一次练习",isPresented: $guide) {
            Button("知道了") { readGuide = true }
        } message: {
            Text("像忍住排气一样轻轻向内上方提起，再完全放松。自然呼吸，不要夹臀。节奏仅作示例，疼痛时请停止并咨询专业人员。")
        }
        .alert("清除全部记录和勋章？",isPresented: $clear) {
            Button("确认清除",role: .destructive) {
                records = Records()
                records.save()
            }
            Button("取消",role: .cancel) {}
        } message: { Text("清除后无法恢复，提醒时间保留。") }
        .onChange(of:scene) { _,phase in
            if phase != .active { running = false } else { today = Date() }
        }
        .task(id:running) { await tick() }
        #if CI_CAPTURE && targetEnvironment(simulator)
        .task {
            let args = ProcessInfo.processInfo.arguments
            if args.contains("-history") {
                screen = .history
                // Publish only the reloaded totals from the isolated CI run.
                if let key = args.first(where: { ["-first-group", "-combined"].contains($0) }) {
                    let file = URL.documentsDirectory.appending(path: "check" + key)
                    try? "\(records.total) \(records.seconds)".write(to:file, atomically:true, encoding:.utf8)
                }
            }
            if args.contains("-book") { screen = .book }
            if args.contains("-settings") { screen = .settings }
            guard args.contains("-capturePractice") else { return }
            let signal = URL.documentsDirectory.appending(path:"start-practice")
            while !FileManager.default.fileExists(atPath:signal.path) {
                do { try await Task.sleep(for:.milliseconds(250)) } catch { return }
            }
            do { try await Task.sleep(for:.seconds(3)) } catch { return }
            if screen == .home && !guide { startPractice() }
        }
        #endif
    }
}
