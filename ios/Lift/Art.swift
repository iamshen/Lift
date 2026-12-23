import SwiftUI

private func reduceMotion(_ system: Bool) -> Bool {
    #if CI_CAPTURE && targetEnvironment(simulator)
    return system || ProcessInfo.processInfo.arguments.contains("-staticMotion")
    #else
    return system
    #endif
}

func glyph(_ name: String, _ size: CGFloat = 22) -> some View {
    Image(name).resizable().renderingMode(.template).scaledToFit()
        .frame(width: size,height: size).accessibilityHidden(true)
}

struct Stage: View {
    var rhythm = Rhythm()
    var elapsed: Double? = nil
    var running = false
    @Environment(\.accessibilityReduceMotion) private var systemReduced
    private var reduced: Bool { reduceMotion(systemReduced) }
    @State private var bob = false

    var body: some View {
        let active = running && !reduced
        let step = (elapsed ?? 0).truncatingRemainder(dividingBy: Double(rhythm.lift + rhythm.relax))
        let up = step < Double(rhythm.lift)
        let position = up ? step / Double(rhythm.lift) : 1 - (step - Double(rhythm.lift)) / Double(rhythm.relax)
        let f = active ? (1 - cos(.pi * position)) / 2 : 0
        let t = min(1, (up ? step : step - Double(rhythm.lift)) / 0.4)
        let eased = t*t*(3-2*t)
        let idle = elapsed == nil && !reduced && bob
        ZStack(alignment: .bottom) {
            Ellipse().fill(Color.brown.opacity(0.21)).frame(width: 164, height: 14)
                .scaleEffect(1 - 0.4*f)
            Image("twinkle").resizable().scaledToFit()
            Image("peach").resizable().aspectRatio(300/230, contentMode: .fit)
                .overlay { if active { Face(t: up ? eased : 1-eased) } }
                .scaleEffect(x: active ? 1.12-0.36*f : 1, y: active ? 0.9+0.16*f : 1, anchor: .bottom)
                .rotationEffect(.degrees(idle ? -3 : 0))
                .offset(y: -14 - 30*f - (idle ? 10 : 0))
        }
        .accessibilityHidden(true)
        .onAppear {
            if elapsed == nil && !reduced {
                withAnimation(.easeInOut(duration: 1.6).repeatForever()) { bob = true }
            }
        }
    }
}

private struct Face: View {
    let t: CGFloat
    var body: some View {
        Canvas { c,size in
            c.scaleBy(x: size.width/300, y: size.height/230)
            c.fill(Path(CGRect(x:89,y:114,width:127,height:39)),with:.color(Color(red:1,green:178/255,blue:141/255)))
            for p in [CGPoint(x:103,y:142),CGPoint(x:201,y:138)] {
                let r = 6 + 2*t
                c.fill(Path(ellipseIn: CGRect(x:p.x-13,y:p.y-r,width:26,height:2*r)),with:.color(Color(red:246/255,green:116/255,blue:89/255)))
            }
            var eyes = Path()
            eyes.move(to: CGPoint(x:114,y:131-11*t))
            eyes.addQuadCurve(to: CGPoint(x:124+6*t,y:124+4*t),control: CGPoint(x:119+3*t,y:124))
            eyes.addQuadCurve(to: CGPoint(x:135-20*t,y:130+4*t),control: CGPoint(x:130-7*t,y:124+7*t))
            eyes.move(to: CGPoint(x:188-t,y:126-9*t))
            eyes.addQuadCurve(to: CGPoint(x:177-6*t,y:120+7*t),control: CGPoint(x:183-4*t,y:120+2*t))
            eyes.addQuadCurve(to: CGPoint(x:167+20*t,y:128+4*t),control: CGPoint(x:172+7*t,y:120+10*t))
            let line = StrokeStyle(lineWidth:5,lineCap:.round,lineJoin:.round)
            c.stroke(eyes,with:.color(ink),style:line)
            var mouth = Path()
            mouth.move(to: CGPoint(x:139+6*t,y:138+4*t))
            mouth.addQuadCurve(to: CGPoint(x:167-6*t,y:136+4*t),control: CGPoint(x:153,y:144-6*t))
            mouth.addQuadCurve(to: CGPoint(x:139+6*t,y:138+4*t),control: CGPoint(x:154,y:166-26*t))
            c.fill(mouth,with:.color(ink))
            c.stroke(mouth,with:.color(ink),style:line)
            c.fill(Path(ellipseIn:CGRect(x:153-7*(1-t),y:146-5*t,width:14*(1-t),height:5*(1-t))),with:.color(coral))
        }
    }
}

struct Confetti: View {
    @Environment(\.accessibilityReduceMotion) private var reduced
    @State private var flying = false
    var body: some View {
        if !reduceMotion(reduced) {
            ZStack {
                ForEach(0..<54, id: \.self) { i in
                    let a = Double(i)*2.4
                    let radius = Double(105 + i%8*18)
                    Capsule().fill([Color.white, coral, butter, Color.purple][i%4])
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
