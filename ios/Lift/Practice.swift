import Foundation
import UserNotifications

struct Rhythm: Codable, Equatable {
    var lift = hold
    var relax = rest
    var duration: Int { (lift + relax) * reps }
    static let presets = [Rhythm(lift: 2), Rhythm(), Rhythm(lift: 5)]
    var name: String {
        guard let i = Self.presets.firstIndex(of: self) else { return "自定义" }
        return ["轻松","标准","进阶"][i]
    }
    var summary: String { "提起 \(lift) 秒 · 放松 \(relax) 秒" }
    func phase(_ second: Int) -> Phase? {
        guard (0..<duration).contains(second) else { return nil }
        let cycle = lift + relax
        let step = second % cycle
        return Phase(round: second / cycle + 1, lifting: step < lift,
                     left: (step < lift ? lift : cycle) - step)
    }
}

struct Phase {
    let round: Int
    let lifting: Bool
    let left: Int
    var stage: Int { (round-1)*2 + (lifting ? 0 : 1) }
}

struct Records: Codable {
    var days: [String:Int]
    var seconds: Int
    var total: Int { days.values.reduce(0,+) }
    init(days: [String:Int] = [:]) {
        self.days = days
        seconds = days.values.reduce(0,+) * 8
    }
    mutating func finish(_ key: String, rhythm: Rhythm) {
        days[key,default:0] += reps
        seconds += rhythm.duration
    }
    static func load() -> Records {
        let prefs = UserDefaults.standard
        if let data = prefs.data(forKey: "records"),
           let records = try? JSONDecoder().decode(Records.self, from: data) { return records }
        return Records(days: prefs.dictionary(forKey: "days") as? [String:Int] ?? [:])
    }
    func save() {
        guard let data = try? JSONEncoder().encode(self) else { return }
        UserDefaults.standard.set(data, forKey: "records")
        UserDefaults.standard.removeObject(forKey: "days")
    }
}

func unlocked(_ total: Int) -> Int { limits.filter { total >= $0 }.count }
var calendar: Calendar { Calendar(identifier: .gregorian) }
func shifted(_ day: Date, _ offset: Int) -> Date {
    calendar.date(byAdding: .day, value: offset, to: calendar.startOfDay(for: day))!
}
func firstDay(_ today: Date) -> Date {
    shifted(today, -84 - (calendar.component(.weekday, from: today)+5)%7)
}
func dayKey(_ date: Date) -> String {
    let parts = calendar.dateComponents([.year, .month, .day], from: date)
    return String(format: "%04d-%02d-%02d", parts.year!, parts.month!, parts.day!)
}
func shortDay(_ date: Date) -> String {
    "\(calendar.component(.month, from: date))月\(calendar.component(.day, from: date))日"
}

enum Daily {
    static let id = "daily"
    static func schedule(_ date: Date) async throws -> Bool {
        let center = UNUserNotificationCenter.current()
        guard try await center.requestAuthorization(options: [.alert, .sound]) else { return false }
        let content = UNMutableNotificationContent()
        content.title = "留一分钟给自己"
        content.sound = .default
        let time = Calendar.current.dateComponents([.hour, .minute], from: date)
        let trigger = UNCalendarNotificationTrigger(dateMatching: time, repeats: true)
        try await center.add(UNNotificationRequest(identifier: id, content: content, trigger: trigger))
        return true
    }

    static func cancel() {
        UNUserNotificationCenter.current().removePendingNotificationRequests(withIdentifiers: [id])
    }
}
