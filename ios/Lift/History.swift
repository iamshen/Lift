import SwiftUI

struct Sticker: View {
    let index: Int
    var locked = false
    var body: some View {
        Image("badge-\(index+1)").resizable().scaledToFit()
            .background(paper, in: Circle()).saturation(locked ? 0 : 1)
            .opacity(locked ? 0.43 : 1).accessibilityHidden(true)
    }
}

struct Book: View {
    let total: Int
    let height: CGFloat
    @State private var detail: Int?
    var body: some View {
        VStack(spacing: 14) {
            HStack {
                Text("勋章贴纸册").font(.title.bold())
                Spacer()
                HStack { glyph("trophy",18); Text("\(unlocked(total)) / \(names.count)").bold() }
                    .padding(10).background(.white.opacity(0.65), in: Capsule())
            }
            LazyVGrid(columns: [GridItem(.flexible()),GridItem(.flexible())], spacing: 18) {
                ForEach(names.indices, id: \.self) { i in
                    let locked = total < limits[i]
                    Button { detail = i } label: {
                        VStack(spacing: 4) {
                            Sticker(index:i,locked:locked).frame(height:max(70,min(106,(height-130)/4-50)))
                            Text(names[i]).bold()
                            HStack(spacing: 3) {
                                glyph(locked ? "lock-keyhole" : "check",14)
                                Text(locked ? "累计 \(limits[i]) 次" : "已获得")
                            }.font(.caption)
                        }.frame(maxWidth:.infinity).contentShape(Rectangle())
                    }.accessibilityIdentifier("badge-\(i)")
                }
            }
        }
        .sheet(isPresented: Binding(get: { detail != nil }, set: { if !$0 { detail = nil } })) {
            if let i = detail {
                VStack(spacing: 16) {
                    Sticker(index:i).frame(height:140)
                    Text(names[i]).font(.title.bold())
                    Text(jokes[i])
                    Text(total >= limits[i] ? "已获得 · 累计 \(limits[i]) 次解锁" : "累计 \(limits[i]) 次解锁 · 目前 \(total) 次").font(.subheadline)
                    Button("关闭") { detail = nil }.frame(minHeight:44)
                }.padding().presentationDetents([.medium,.large]).presentationBackground(lilac)
            }
        }
    }
}

struct History: View {
    let records: Records
    let today: Date
    let clear: () -> Void
    @State private var selection: Date?
    private var selected: Date { selection ?? today }
    private func groups(_ date: Date) -> Int { (records.days[dayKey(date)] ?? 0)/reps }
    private func cell(_ day: Date) -> some View {
        let n = groups(day)
        return Button { selection = day } label: {
            RoundedRectangle(cornerRadius:4).fill(gridColors[min(3,n)])
                .overlay {
                    if calendar.isDate(day,inSameDayAs:selected) {
                        RoundedRectangle(cornerRadius:4).strokeBorder(ink,lineWidth:2)
                    }
                }.aspectRatio(1,contentMode:.fit)
        }.accessibilityLabel("\(dayKey(day))，\(n) 组，\(n*reps) 次").accessibilityIdentifier("day-\(dayKey(day))")
    }
    private var grid: some View {
        VStack(spacing:4) {
            HStack {
                Text("近 13 周").font(.headline)
                Spacer()
                HStack(spacing:3) {
                    Text("少")
                    ForEach(0..<4) { i in
                        RoundedRectangle(cornerRadius:2).fill(gridColors[i]).frame(width:10,height:10)
                    }
                    Text("多")
                }.font(.caption)
            }.padding(.bottom,8)
            ForEach(0..<7) { row in
                HStack(spacing:4) {
                    Text(["一","","三","","五","","日"][row]).font(.caption).frame(width:18)
                    ForEach(0..<13) { col in
                        let day = shifted(firstDay(today),col*7+row)
                        if day <= today { cell(day) }
                        else { Color.clear.aspectRatio(1,contentMode:.fit) }
                    }
                }
            }
            Text("\(shortDay(selected))　\(groups(selected)) 组 · \(groups(selected)*reps) 次")
                .font(.subheadline).frame(maxWidth:.infinity,alignment:.leading).padding(.top,8).accessibilityIdentifier("selected-day")
        }
    }
    private func bar(_ date: Date, maximum: Int) -> some View {
        let n = groups(date)
        let active = calendar.isDate(date,inSameDayAs:selected)
        return Button { selection = date } label: {
            VStack(spacing:4) {
                Spacer(minLength:0)
                if n > 0 { Text("\(n)").font(.caption) }
                RoundedRectangle(cornerRadius:4).fill(active ? gridColors[3] : mint)
                    .frame(height:max(4,54*CGFloat(n)/CGFloat(maximum)))
                Text(calendar.isDate(date,inSameDayAs:today) ? "今" : "\(calendar.component(.day,from:date))")
                    .font(.footnote).fontWeight(active ? .heavy : .regular)
            }.frame(maxWidth:.infinity,minHeight:98).contentShape(Rectangle())
        }.accessibilityLabel("\(dayKey(date))，\(n) 组").accessibilityIdentifier("bar-\(dayKey(date))")
    }
    var body: some View {
        let week = (-6...0).map { shifted(today,$0) }
        let counts = week.map(groups)
        let seconds = records.seconds
        let duration = (1...59).contains(seconds) ? "\(seconds) 秒" : "\((seconds+30)/60) 分钟"
        VStack(spacing:12) {
            HStack {
                Text("练习记录").font(.title.bold())
                Spacer()
                Menu {
                    Button("回到今天") { selection = nil }
                    Button("清除记录",role:.destructive,action:clear)
                } label: { glyph("calendar-days").frame(width:44,height:44) }
                    .accessibilityLabel("记录管理")
            }
            Spacer(minLength:0)
            VStack(alignment:.leading,spacing:4) {
                Text("累计轻提").bold()
                HStack(alignment:.firstTextBaseline) {
                    Text("\(records.total)").font(.system(size:48,weight:.black)).minimumScaleFactor(0.6).accessibilityIdentifier("total")
                    Text("次")
                }
                Text("练了 \(records.days.count) 天　·　共 \(duration)").font(.footnote)
            }.padding(18).frame(maxWidth:.infinity,alignment:.leading)
                .background(alignment:.bottomTrailing) {
                    Sticker(index:4).frame(width:100,height:100).rotationEffect(.degrees(12)).offset(y:12)
                }.background(mint).clipShape(RoundedRectangle(cornerRadius:22))
            Spacer(minLength:0)
            grid
            Spacer(minLength:0)
            VStack {
                HStack {
                    Text("近 7 天").font(.headline)
                    Spacer()
                    Text("共 \(counts.reduce(0,+)) 组").font(.footnote)
                }
                HStack(alignment:.bottom,spacing:12) {
                    ForEach(week,id:\.self) { date in bar(date,maximum:max(1,counts.max() ?? 0)) }
                }
            }
        }
    }
}
