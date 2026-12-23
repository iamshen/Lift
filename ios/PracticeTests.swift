import Foundation

@main
struct PracticeTests {
    static func main() {
        let normal = Rhythm()
        precondition(normal.duration == 48)
        precondition(normal.phase(0)?.left == 3 && normal.phase(3)?.left == 5)
        precondition(normal.phase(8)?.round == 2 && normal.phase(47)?.left == 1)
        precondition(normal.phase(-1) == nil && normal.phase(48) == nil)
        for a in 1...10 {
            for b in 1...10 {
                let r = Rhythm(lift: a, relax: b)
                precondition(r.duration == 6 * (a+b))
                let stages = (0..<r.duration).compactMap { r.phase($0)?.stage }
                precondition(Set(stages).count == 12 && r.phase(r.duration) == nil)
                precondition(r.phase(a)?.lifting == false)
            }
        }
        let old = ["2025-12-31":12]
        var records = Records(days: old)
        precondition(records.seconds == 96)
        records.finish("2026-01-01", rhythm: Rhythm(lift: 1, relax: 1))
        precondition(records.seconds == 108 && records.total == 18 && records.days.count == 2)
        let date = calendar.date(from: DateComponents(year: 2026, month: 1, day: 1))!
        precondition(dayKey(firstDay(date)) == "2025-10-06")
        for (i, limit) in limits.enumerated() {
            precondition(unlocked(limit-1) == i && unlocked(limit) == i+1)
        }
        print("Practice tests passed")
    }
}
