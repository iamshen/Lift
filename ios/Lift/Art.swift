import SwiftUI

struct Flower: View {
    let number: Int
    var scale: CGFloat = 1
    @Environment(\.accessibilityReduceMotion) private var reduced
    var body: some View {
        ZStack {
            ZStack {
                ForEach(0..<12, id: \.self) { i in
                    Ellipse()
                        .fill(LinearGradient(colors: [sky, blue], startPoint: .leading, endPoint: .trailing).opacity(0.34))
                        .overlay(Ellipse().stroke(.white.opacity(0.52)))
                        .frame(width: 124, height: 174)
                        .offset(y: -53)
                        .rotationEffect(.degrees(Double(i)*30))
                }
            }
            .scaleEffect(reduced ? 1 : scale)
            Circle().fill(.white.opacity(0.94)).frame(width: 128)
            VStack {
                Text(String(number)).font(.system(size: 52, weight: .bold, design: .rounded)).monospacedDigit()
                Text("秒")
            }
        }.frame(width: 284, height: 284)
    }
}

struct Confetti: View {
    @Environment(\.accessibilityReduceMotion) private var reduced
    @State private var flying = false
    var body: some View {
        if !reduced {
            ZStack {
                ForEach(0..<54, id: \.self) { i in
                    let a = Double(i)*2.4
                    let radius = Double(105 + i%8*18)
                    Capsule().fill([sky, blue, sun][i%3])
                        .frame(width: 6, height: 14)
                        .rotationEffect(.degrees(flying ? Double(i*53) : 0))
                        .offset(x: flying ? radius*cos(a) : 0, y: flying ? radius*sin(a)+115 : -80)
                        .opacity(flying ? 0 : 1)
                }
            }.onAppear { withAnimation(.easeOut(duration: 1.7)) { flying = true } }
            .allowsHitTesting(false).accessibilityHidden(true)
        }
    }
}

struct History: View {
    let log: [String:Int]
    let today: Date
    @State private var selected = dayKey(Date())
    private var calendar: Calendar { Calendar(identifier: .gregorian) }
    private func day(_ index: Int) -> Date {
        let weekday = (calendar.component(.weekday, from: today) + 5) % 7
        return calendar.date(byAdding: .day, value: index - 84 - weekday, to: today)!
    }
    var body: some View {
        Text("近 13 周 · 周一至周日")
        Grid(horizontalSpacing: 4, verticalSpacing: 4) {
            ForEach(0..<7, id: \.self) { row in
                GridRow {
                    ForEach(0..<13, id: \.self) { col in
                        let key = dayKey(day(col*7+row))
                        let n = log[key, default: 0]
                        Button { selected = key } label: {
                            RoundedRectangle(cornerRadius: 4)
                                .fill([empty, one, two, blue][min(n/reps,3)])
                                .aspectRatio(1,contentMode: .fit)
                                .overlay(RoundedRectangle(cornerRadius: 4).stroke(ink,lineWidth: key == selected ? 2 : 0))
                        }
                        .buttonStyle(.plain).accessibilityLabel("\(key) 共 \(n) 次")
                        .opacity(key > dayKey(today) ? 0 : 1).disabled(key > dayKey(today))
                    }
                }
            }
        }
        Text("\(selected)　\(log[selected, default: 0]) 次")
        Text("我的勋章").font(.title2.bold())
        LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 4), spacing: 18) {
            ForEach(limits.indices, id: \.self) { i in
                let earned = log.values.reduce(0,+) >= limits[i]
                VStack {
                    ZStack {
                        ForEach(0..<(4+i), id: \.self) { j in
                            Ellipse().fill(earned ? blue.opacity(0.75) : empty)
                                .frame(width: 14,height: 23).offset(y: -10)
                                .rotationEffect(.degrees(Double(j)*360/Double(4+i)))
                        }
                        Circle().fill(earned ? sun : quiet).frame(width: 12)
                    }.frame(height: 50)
                    Text((earned ? "✓ " : "") + names[i])
                    Text("\(limits[i])次").font(.caption)
                }.font(.subheadline)
            }
        }
    }
}
