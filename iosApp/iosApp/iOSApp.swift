import Shared
import SwiftUI

/// То же, что MainActivity на Android: запускает Koin, показывает общий экран App()
/// и передаёт в него ссылки mebelshow.com, которыми открыли приложение.
@main
struct iOSApp: App {
    init() {
        MainViewControllerKt.startKoin()
    }

    var body: some Scene {
        WindowGroup {
            ComposeView()
                // Compose сам отступает от выреза и полосок системы, как на Android (edge-to-edge).
                .ignoresSafeArea()
                .onOpenURL { url in
                    MainViewControllerKt.openIncomingLink(url: url.absoluteString)
                }
                // Universal Links: ссылка из Telegram или Safari на mebelshow.com/...
                .onContinueUserActivity(NSUserActivityTypeBrowsingWeb) { activity in
                    if let url = activity.webpageURL {
                        MainViewControllerKt.openIncomingLink(url: url.absoluteString)
                    }
                }
        }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
