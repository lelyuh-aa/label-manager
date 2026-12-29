import SharedApp
import SwiftUI
import UIKit

/// The shared Compose UI, edge to edge: its screens keep themselves clear of the status bar, the
/// home indicator and the keyboard, so the safe area is ignored here.
struct ContentView: View {

    var body: some View {
        ComposeView()
            .ignoresSafeArea()
    }
}

/// The view controller of the shared UI from the `SharedApp` framework.
private struct ComposeView: UIViewControllerRepresentable {

    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
