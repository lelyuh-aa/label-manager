import SharedApp
import SwiftUI

/// The iOS app. It starts the shared Kotlin part once, before the first screen, and shows the
/// shared Compose UI.
@main
struct LabelManagerApp: App {

    init() {
        LabelManagerEntryKt.startLabelManager()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
