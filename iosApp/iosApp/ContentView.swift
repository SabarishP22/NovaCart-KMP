import UIKit
import SwiftUI
import Shared

/// Hosts the shared Compose Multiplatform UI inside SwiftUI.
struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Self.Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Self.Context) {}
}

/// Root view. Forwards `novacart://` links to the shared Kotlin deep-link router.
struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea()
            .onOpenURL { url in
                DeepLinksKt.handleDeepLink(url: url.absoluteString)
            }
    }
}
