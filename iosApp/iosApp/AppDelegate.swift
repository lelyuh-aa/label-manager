import SharedApp
import UIKit

/// Starts the shared Kotlin part once, when the app has launched and before the first screen.
///
/// This is not done in the initializer of the SwiftUI app: iOS may run that ahead of time, to prepare
/// an app the user has not opened.
final class AppDelegate: NSObject, UIApplicationDelegate {

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        LabelManagerEntryKt.startLabelManager()
        return true
    }
}
