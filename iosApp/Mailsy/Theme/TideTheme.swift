import SwiftUI

struct TidePalette {
    let isDark: Bool
    let background: Color
    let surfaceCard: Color
    let surfaceRaised: Color
    let surfaceInput: Color
    let surfaceSelected: Color
    let border: Color
    let borderSubtle: Color
    let accent: Color
    let onAccent: Color
    let accentSoft: Color
    let accentBadgeBg: Color
    let live: Color
    let onLive: Color
    let liveRingBg: Color
    let codeBannerBg: Color
    let codeBannerBorder: Color
    let codeBannerLabel: Color
    let unreadDot: Color
    let textPrimary: Color
    let textRead: Color
    let textSecondary: Color
    let textMuted: Color
    let destructiveBg: Color
    let destructiveText: Color
    let avatarInk: Color

    static let dark = TidePalette(
        isDark: true,
        background: Color(hex: 0x0A0F11),
        surfaceCard: Color(hex: 0x12181B),
        surfaceRaised: Color(hex: 0x172024),
        surfaceInput: Color(hex: 0x0C1113),
        surfaceSelected: Color(hex: 0x202D32),
        border: Color(hex: 0x222E33),
        borderSubtle: Color(hex: 0x1A2327),
        accent: Color(hex: 0x1E7A86),
        onAccent: Color.white,
        accentSoft: Color(hex: 0x8BD2DC),
        accentBadgeBg: Color(hex: 0x184A52),
        live: Color(hex: 0xC4EBDD),
        onLive: Color(hex: 0x07130F),
        liveRingBg: Color(hex: 0x1A2929),
        codeBannerBg: Color(hex: 0x0E262B),
        codeBannerBorder: Color(hex: 0x1C444B),
        codeBannerLabel: Color(hex: 0x8BB5BC),
        unreadDot: Color(hex: 0x1E8E9B),
        textPrimary: Color(hex: 0xF0F6F8),
        textRead: Color(hex: 0xB8C6CB),
        textSecondary: Color(hex: 0x8C9BA1),
        textMuted: Color(hex: 0x6B7B81),
        destructiveBg: Color(hex: 0x4B1D21),
        destructiveText: Color(hex: 0xF08A8E),
        avatarInk: Color(hex: 0x0B0D14)
    )

    static let light = TidePalette(
        isDark: false,
        background: Color(hex: 0xF2F6F7),
        surfaceCard: Color.white,
        surfaceRaised: Color(hex: 0xE4ECEE),
        surfaceInput: Color(hex: 0xF6F9FA),
        surfaceSelected: Color(hex: 0xD5E3E7),
        border: Color(hex: 0xD4DFE3),
        borderSubtle: Color(hex: 0xE2EBEF),
        accent: Color(hex: 0x1E7A86),
        onAccent: Color.white,
        accentSoft: Color(hex: 0x1E7A86),
        accentBadgeBg: Color(hex: 0x1E7A86),
        live: Color(hex: 0xC4EBDD),
        onLive: Color(hex: 0x07130F),
        liveRingBg: Color(hex: 0xD8EFE6),
        codeBannerBg: Color(hex: 0xE1F2F4),
        codeBannerBorder: Color(hex: 0xB5DDE2),
        codeBannerLabel: Color(hex: 0x1A616B),
        unreadDot: Color(hex: 0x1E7A86),
        textPrimary: Color(hex: 0x10191C),
        textRead: Color(hex: 0x3E4D52),
        textSecondary: Color(hex: 0x526065),
        textMuted: Color(hex: 0x7B8A8F),
        destructiveBg: Color(hex: 0xF9DADA),
        destructiveText: Color(hex: 0xB3343C),
        avatarInk: Color(hex: 0x0B0D14)
    )

    static func avatarColor(for domain: String) -> Color {
        let palette: [Color] = [
            Color(hex: 0xC5CBD9),
            Color(hex: 0xF2926F),
            Color(hex: 0xA596FF),
            Color(hex: 0x7FB2F0),
            Color(hex: 0xE2C178),
            Color(hex: 0x78BDB0),
            Color(hex: 0xD9D4CB),
        ]
        switch domain.lowercased() {
        case "github.com": return palette[0]
        case "figma.com": return palette[1]
        case "stripe.com": return palette[2]
        case "linear.app": return palette[3]
        case "vercel.com": return palette[4]
        default:
            let hash = domain.lowercased().unicodeScalars.reduce(0) { ($0 &* 31) &+ Int($1.value) }
            return palette[abs(hash) % palette.count]
        }
    }
}

private struct TidePaletteKey: EnvironmentKey {
    static let defaultValue: TidePalette = .dark
}

extension EnvironmentValues {
    var tide: TidePalette {
        get { self[TidePaletteKey.self] }
        set { self[TidePaletteKey.self] = newValue }
    }
}

extension Color {
    init(hex: UInt32, alpha: Double = 1.0) {
        let r = Double((hex >> 16) & 0xFF) / 255.0
        let g = Double((hex >> 8) & 0xFF) / 255.0
        let b = Double(hex & 0xFF) / 255.0
        self.init(.sRGB, red: r, green: g, blue: b, opacity: alpha)
    }
}

struct ListeningDotView: View {
    @Environment(\.tide) private var tide
    let isConnected: Bool
    var dotSize: CGFloat = 7
    var showHalo: Bool = true
    @State private var pulsing = false

    var body: some View {
        Group {
            if showHalo {
                ZStack {
                    Circle()
                        .fill(isConnected ? tide.liveRingBg : tide.surfaceRaised)
                        .frame(width: dotSize + 11, height: dotSize + 11)
                    Circle()
                        .fill(isConnected ? tide.live : tide.textMuted)
                        .frame(width: dotSize, height: dotSize)
                        .opacity(isConnected ? (pulsing ? 0.35 : 1.0) : 1.0)
                }
            } else {
                Circle()
                    .fill(isConnected ? tide.live : tide.textMuted)
                    .frame(width: dotSize, height: dotSize)
                    .opacity(isConnected ? (pulsing ? 0.35 : 1.0) : 1.0)
            }
        }
        .onAppear {
            guard isConnected else { return }
            withAnimation(.easeInOut(duration: 1.1).repeatForever(autoreverses: true)) {
                pulsing = true
            }
        }
    }
}

struct TideAvatarView: View {
    @Environment(\.tide) private var tide
    let initial: String
    let domain: String
    var size: CGFloat = 42

    var body: some View {
        Circle()
            .fill(TidePalette.avatarColor(for: domain))
            .frame(width: size, height: size)
            .overlay(
                Text(initial)
                    .font(.system(size: size * 0.43, weight: .semibold))
                    .foregroundStyle(tide.avatarInk)
            )
    }
}
