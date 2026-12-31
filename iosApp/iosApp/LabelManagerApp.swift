import SwiftUI

/// The iOS app. It shows the shared Compose UI; `AppDelegate` starts the shared Kotlin part.
@main
struct LabelManagerApp: App {

    @UIApplicationDelegateAdaptor(AppDelegate.self) private var appDelegate

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
