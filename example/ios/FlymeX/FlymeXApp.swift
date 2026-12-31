import Gallery
import SwiftUI

@main
struct FlymeXApp: App {
    var body: some Scene {
        WindowGroup {
            GalleryView().ignoresSafeArea()
        }
    }
}

struct GalleryView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController { Main_iosKt.GalleryViewController() }
    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
