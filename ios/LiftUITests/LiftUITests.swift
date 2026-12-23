import XCTest

#if targetEnvironment(simulator)
final class LiftUITests: XCTestCase {
    private let app = XCUIApplication(bundleIdentifier: "app.lift.interactions")

    override func setUp() {
        continueAfterFailure = false
        app.launch()
    }

    override func tearDown() {
        if testRun?.failureCount != 0 {
            print(app.debugDescription.prefix(16000))
        }
        app.terminate()
    }

    private func tap(_ name: String) {
        let button = app.buttons[name].firstMatch
        XCTAssertTrue(button.waitForExistence(timeout: 10), "Missing button \(name)")
        button.tap()
    }

    private func see(_ label: String, timeout: TimeInterval = 10) {
        XCTAssertTrue(app.staticTexts[label].firstMatch.waitForExistence(timeout: timeout), "Missing \(label)")
    }

    private func total(_ n: Int) {
        see("练习记录")
        XCTAssertEqual(app.staticTexts["total"].label, String(n))
    }

    func test01GuideAndPause() {
        see("第一次练习")
        tap("知道了")
        tap("第一次怎么练？")
        tap("知道了")
        tap("开始练习")
        sleep(2)
        tap("pause-resume")
        see("已暂停，请放松")
        let countdown = app.descendants(matching:.any)["countdown"].firstMatch
        let frozen = countdown.label
        XCTAssertFalse(frozen.isEmpty)
        sleep(10)
        see("已暂停，请放松")
        XCTAssertEqual(countdown.label,frozen)
        tap("pause-resume")
        XCUIDevice.shared.press(.home)
        sleep(60)
        app.activate()
        see("已暂停，请放松")
        tap("discard")
        tap("tab-1")
        total(0)
    }

    func test02FinishAndHistory() {
        tap("开始练习")
        see("提得漂亮！", timeout: 75)
        see("新勋章 · 初来乍提")
        tap("查看记录")
        total(6)
        let calendar = Calendar(identifier: .gregorian)
        let formatter = DateFormatter()
        formatter.dateFormat = "yyyy-MM-dd"
        let now = Date()
        let yesterday = calendar.date(byAdding: .day, value: -1, to: now)!
        tap("day-" + formatter.string(from: yesterday))
        XCTAssertTrue(app.staticTexts["selected-day"].label.contains("0 组"))
        tap("bar-" + formatter.string(from: now))
        XCTAssertTrue(app.staticTexts["selected-day"].label.contains("1 组"))
        tap("bar-" + formatter.string(from: yesterday))
        tap("记录管理")
        tap("回到今天")
        XCTAssertTrue(app.staticTexts["selected-day"].label.contains("1 组"))
        tap("tab-0")
        see("今天，提过啦！")
        tap("tab-1")
        total(6)
    }

    func test03Stickers() {
        tap("tab-2")
        see("勋章贴纸册")
        for (index,name) in ["初来乍提","摸鱼有术","带薪提肛","肛铁侠","提界顶流","原地飞升","提外来客","万有引力"].enumerated() {
            tap("badge-\(index)")
            see(name)
            tap("关闭")
        }
    }

    func test04Rhythms() {
        tap("设置")
        let toggle = app.switches.firstMatch
        XCTAssertEqual(toggle.value as? String, "1")
        toggle.coordinate(withNormalizedOffset: CGVector(dx:0.92,dy:0.5)).tap()
        XCTAssertEqual(toggle.value as? String, "0")
        for i in [0,2,1] {
            tap("rhythm")
            tap("preset-\(i)")
            XCTAssertTrue(app.buttons["rhythm"].label.contains(["轻松","标准","进阶"][i]))
        }
        tap("rhythm")
        tap("自定义")
        see("自定义节奏")
        tap("返回节奏选择")
        tap("自定义")
        let plus = app.steppers.firstMatch.coordinate(withNormalizedOffset:CGVector(dx:1,dy:0.5))
            .withOffset(CGVector(dx:-23,dy:0))
        plus.tap()
        see("6 次 · 54 秒")
        for (index, count) in [3,4].enumerated() {
            let stepper = app.steppers.element(boundBy:index)
            XCTAssertTrue(stepper.waitForExistence(timeout:5))
            let minus = stepper.coordinate(withNormalizedOffset:CGVector(dx:1,dy:0.5))
                .withOffset(CGVector(dx:-70,dy:0))
            for _ in 0..<count { minus.tap() }
        }
        see("6 次 · 12 秒")
        tap("确定")
        tap("rhythm")
        tap("preset-1")
        tap("rhythm")
        tap("自定义")
        see("6 次 · 12 秒")
        tap("确定")
        app.terminate()
        app.launch()
        see("12 秒")
        tap("设置")
        XCTAssertEqual(toggle.value as? String, "0")
        tap("返回首页")
        tap("开始练习")
        see("提得漂亮！",timeout:30)
        tap("完成")
        tap("tab-1")
        total(12)
        for n in [18,24,30] {
            tap("tab-0")
            tap("开始练习")
            see("提得漂亮！",timeout:30)
            if n == 30 { see("新勋章 · 摸鱼有术") }
            tap("查看记录")
            total(n)
            XCTAssertTrue(app.staticTexts["selected-day"].label.contains("\(n/6) 组"))
        }
        tap("tab-2")
        see("2 / 8")
        tap("badge-1")
        see("已获得 · 累计 30 次解锁")
        tap("关闭")
    }

    func test05Reminder() {
        tap("设置")
        tap("reminder")
        tap("取消")
        tap("reminder")
        let wheels = app.pickerWheels
        XCTAssertTrue(wheels.firstMatch.waitForExistence(timeout:5))
        wheels.element(boundBy:1).swipeUp()
        tap("确定")
        let springboard = XCUIApplication(bundleIdentifier:"com.apple.springboard")
        let allow = springboard.buttons.matching(NSPredicate(format:"label IN %@", ["Allow","允许"])).firstMatch
        XCTAssertTrue(allow.waitForExistence(timeout:15))
        allow.tap()
        XCTAssertTrue(app.buttons["关闭提醒"].waitForExistence(timeout:10))
        let before = app.buttons["reminder"].label
        tap("reminder")
        wheels.element(boundBy:1).swipeUp()
        tap("确定")
        XCTAssertTrue(app.buttons["关闭提醒"].waitForExistence(timeout:10))
        XCTAssertNotEqual(app.buttons["reminder"].label,before)
    }

    func test06ClearAndDisable() {
        tap("tab-1")
        total(30)
        tap("记录管理")
        tap("清除记录")
        tap("取消")
        total(30)
        tap("记录管理")
        tap("清除记录")
        tap("确认清除")
        total(0)
        tap("tab-2")
        see("0 / 8")
        tap("tab-0")
        tap("设置")
        tap("关闭提醒")
        XCTAssertFalse(app.buttons["关闭提醒"].exists)
        tap("返回首页")
        tap("开始练习")
        tap("暂停")
        see("已暂停，请放松")
        tap("结束且不记录")
        app.terminate()
        app.launch()
        tap("tab-1")
        total(0)
    }
}

final class DeniedTests: XCTestCase {
    func testDeclineAndPractice() {
        continueAfterFailure = false
        let app = XCUIApplication(bundleIdentifier:"app.lift.declined")
        app.launch()
        app.buttons["知道了"].tap()
        app.buttons["设置"].tap()
        app.buttons["reminder"].tap()
        app.buttons["确定"].tap()
        let system = XCUIApplication(bundleIdentifier:"com.apple.springboard")
        let deny = system.buttons.matching(NSPredicate(format:"label IN %@", ["Don’t Allow","Don't Allow","不允许"])).firstMatch
        XCTAssertTrue(deny.waitForExistence(timeout:15))
        deny.tap()
        XCTAssertTrue(app.staticTexts["请在系统设置中允许通知"].waitForExistence(timeout:10))
        XCTAssertFalse(app.buttons["关闭提醒"].exists)
        app.buttons["返回首页"].tap()
        app.buttons["开始练习"].tap()
        XCTAssertTrue(app.buttons["pause-resume"].waitForExistence(timeout:10))
        app.buttons["pause-resume"].tap()
        app.buttons["discard"].tap()
    }
}
#endif
