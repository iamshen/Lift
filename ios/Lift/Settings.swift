import SwiftUI

struct Settings: View {
    @Binding var rhythm: Rhythm
    @Binding var vibration: Bool
    let back: () -> Void
    @AppStorage("time") private var time = ""
    @AppStorage("customLift") private var customLift = hold
    @AppStorage("customRelax") private var customRelax = rest
    @State private var choice = Date()
    @State private var draft = Rhythm()
    @State private var choosing = false
    @State private var reminder = false
    @State private var editing = false
    @State private var saving = false
    @State private var error = ""

    private func saveTime() {
        saving = true
        Task { @MainActor in
            defer { saving = false }
            do {
                if try await Daily.schedule(choice) {
                    time = String(format:"%02d:%02d",calendar.component(.hour,from:choice),calendar.component(.minute,from:choice))
                    error = ""
                } else { error = "请在系统设置中允许通知" }
            } catch { self.error = "设置失败，请稍后重试" }
            reminder = false
        }
    }

    private func row(_ title: String, _ note: String) -> some View {
        VStack(alignment:.leading,spacing:5) {
            Text(title).bold()
            Text(note).font(.subheadline).foregroundStyle(ink.opacity(0.7))
        }.frame(maxWidth:.infinity,alignment:.leading)
    }

    private var picker: some View {
        VStack(spacing:20) {
            if editing {
                HStack {
                    Button { editing = false } label: { glyph("arrow-left").frame(width:44,height:44) }
                        .accessibilityLabel("返回节奏选择")
                    Text("自定义节奏").font(.title2.bold())
                    Spacer()
                }
                Text("\(reps) 次 · \(draft.duration) 秒")
                Stepper("提起 \(draft.lift) 秒",value:$draft.lift,in:1...10)
                Stepper("放松 \(draft.relax) 秒",value:$draft.relax,in:1...10)
                primary("确定") {
                    customLift = draft.lift
                    customRelax = draft.relax
                    rhythm = draft
                    choosing = false
                }
            } else {
                Text("练习节奏").font(.title2.bold())
                ForEach(Rhythm.presets.indices,id:\.self) { i in
                    let r = Rhythm.presets[i]
                    Button { rhythm = r; choosing = false } label: {
                        HStack {
                            row(r.name,r.summary)
                            Text("\(r.duration) 秒")
                            if rhythm == r { glyph("check") }
                        }.contentShape(Rectangle())
                    }.accessibilityIdentifier("preset-\(i)")
                }
                Button {
                    draft = Rhythm(lift:customLift,relax:customRelax)
                    editing = true
                } label: {
                    HStack {
                        Text("自定义").bold()
                        Spacer()
                        if !Rhythm.presets.contains(rhythm) { Text("已选") }
                        glyph("chevron-right")
                    }.frame(minHeight:44).contentShape(Rectangle())
                }
            }
        }.padding(24).presentationDetents([.medium,.large]).presentationBackground(paper)
    }

    var body: some View {
        VStack(spacing:22) {
            HStack {
                Button(action:back) { glyph("arrow-left").frame(width:44,height:44) }.accessibilityLabel("返回首页")
                Text("设置").font(.title.bold())
                Spacer()
            }
            Button { editing = false; choosing = true } label: {
                HStack {
                    row("练习节奏",rhythm.summary)
                    Text(rhythm.name)
                    glyph("chevron-right",18)
                }.contentShape(Rectangle())
            }.accessibilityIdentifier("rhythm").sheet(isPresented:$choosing) { picker }
            Divider()
            Toggle(isOn:$vibration) { row("阶段震动","提起、放松时轻震") }.tint(gridColors[3])
            Divider()
            Button {
                let parser = DateFormatter()
                parser.dateFormat = "HH:mm"
                choice = parser.date(from:time) ?? DateFormatter.dateFormatTime(time) ?? parser.date(from:"20:00") ?? Date()
                reminder = true
            } label: {
                HStack {
                    row("每日提醒","留一分钟给自己")
                    Text(time.isEmpty ? "选择时间" : time)
                    glyph("chevron-right",18)
                }.contentShape(Rectangle())
            }.accessibilityIdentifier("reminder").sheet(isPresented:$reminder) {
                VStack {
                    Text("每日提醒").font(.title2.bold())
                    DatePicker("提醒时间",selection:$choice,displayedComponents:.hourAndMinute)
                        .datePickerStyle(.wheel).labelsHidden()
                    HStack {
                        Button("取消") { reminder = false }.frame(width:80,height:50)
                        primary("确定",action:saveTime)
                    }
                }.padding().disabled(saving).interactiveDismissDisabled(saving)
                    .presentationDetents([.medium,.large]).presentationBackground(paper)
            }
            if !error.isEmpty { Text(error) }
            if !time.isEmpty { Button("关闭提醒") { Daily.cancel(); time = ""; error = "" } }
            Divider()
            HStack {
                Text("当前版本")
                Spacer()
                Text(Bundle.main.object(forInfoDictionaryKey:"CFBundleShortVersionString") as? String ?? "")
            }
        }
    }
}

private extension DateFormatter {
    static func dateFormatTime(_ value: String) -> Date? {
        let parser = DateFormatter()
        parser.timeStyle = .short
        return parser.date(from:value)
    }
}
