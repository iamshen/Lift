import SwiftUI
import UserNotifications

let duration = (hold + rest) * reps

struct Phase {
    let second: Int
    var step: Int { second % (hold + rest) }
    var lifting: Bool { step < hold }
    var round: Int { second / (hold + rest) + 1 }
    var left: Int { (lifting ? hold : hold + rest) - step }
}

func dayKey(_ date: Date) -> String {
    let parts = Calendar(identifier: .gregorian).dateComponents([.year, .month, .day], from: date)
    return String(format: "%04d-%02d-%02d", parts.year!, parts.month!, parts.day!)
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
