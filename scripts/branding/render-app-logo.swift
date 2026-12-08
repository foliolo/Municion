// Renders the startup logo for every place that shows it, from one master image.
//
//   swift scripts/branding/render-app-logo.swift        (run from the repository root)
//
// The logo is 96 dp with 20 dp rounded corners. It is pre-rendered per density so that nothing
// rescales it at runtime: Compose drew the 1024 px master at 96 dp with a bilinear filter (jagged
// edges) and the Android splash enlarged the 108 dp launcher foreground to 240 dp (blurry).
// The same pixels go to:
//   - shared composeResources  drawable-<density>/app_logo_rounded.png  (startup screen and login)
//   - Android res              drawable-<density>/splash_logo.png       (system splash, via splash_icon.xml)
//   - iOS Assets.xcassets      LaunchLogo.imageset                      (launch screen)
// Keep the three in sync by re-running this script whenever the master changes.
//
// Master: scripts/branding/app_logo_1024.png. The original artwork is 512 px (the Play Store icon);
// the master is a smoothed enlargement of it, so 96 dp at 4x (384 px) is within its real detail.

import Accelerate
import AppKit

let logoDp = 96.0
let cornerDp = 20.0
let densities: [(qualifier: String, scale: Double, iosSuffix: String?)] = [
    ("mdpi", 1, ""),
    ("hdpi", 1.5, nil),
    ("xhdpi", 2, "@2x"),
    ("xxhdpi", 3, "@3x"),
    ("xxxhdpi", 4, nil),
]

let root = FileManager.default.currentDirectoryPath
let masterPath = "\(root)/scripts/branding/app_logo_1024.png"
guard let master = NSImage(contentsOfFile: masterPath)?.cgImage(forProposedRect: nil, context: nil, hints: nil) else {
    FileHandle.standardError.write("Master not found at \(masterPath). Run from the repository root.\n".data(using: .utf8)!)
    exit(1)
}

var format = vImage_CGImageFormat(
    bitsPerComponent: 8,
    bitsPerPixel: 32,
    colorSpace: nil, // sRGB
    bitmapInfo: CGBitmapInfo(rawValue: CGImageAlphaInfo.premultipliedLast.rawValue),
    version: 0,
    decode: nil,
    renderingIntent: .defaultIntent
)

/// Lanczos resampling: band-limits the image before reducing it, so edges stay smooth.
func resample(_ image: CGImage, side: Int) -> CGImage {
    var source = vImage_Buffer()
    precondition(vImageBuffer_InitWithCGImage(&source, &format, nil, image, vImage_Flags(kvImageNoFlags)) == kvImageNoError)
    defer { free(source.data) }
    var destination = vImage_Buffer()
    precondition(vImageBuffer_Init(&destination, vImagePixelCount(side), vImagePixelCount(side), 32, vImage_Flags(kvImageNoFlags)) == kvImageNoError)
    defer { free(destination.data) }
    precondition(vImageScale_ARGB8888(&source, &destination, nil, vImage_Flags(kvImageHighQualityResampling)) == kvImageNoError)
    var error = vImage_Error(kvImageNoError)
    return vImageCreateCGImageFromBuffer(&destination, &format, nil, nil, vImage_Flags(kvImageNoFlags), &error)!.takeRetainedValue()
}

/// Clips to a rounded rectangle with antialiased corners, at the image's own pixel size.
func rounded(_ image: CGImage, radius: CGFloat) -> CGImage {
    let side = image.width
    let context = CGContext(
        data: nil, width: side, height: side, bitsPerComponent: 8, bytesPerRow: 0,
        space: CGColorSpace(name: CGColorSpace.sRGB)!, bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
    )!
    let rect = CGRect(x: 0, y: 0, width: side, height: side)
    context.addPath(CGPath(roundedRect: rect, cornerWidth: radius, cornerHeight: radius, transform: nil))
    context.clip()
    context.interpolationQuality = .none
    context.draw(image, in: rect)
    return context.makeImage()!
}

func write(_ image: CGImage, to relativePath: String) {
    let url = URL(fileURLWithPath: "\(root)/\(relativePath)")
    try! FileManager.default.createDirectory(at: url.deletingLastPathComponent(), withIntermediateDirectories: true)
    try! NSBitmapImageRep(cgImage: image).representation(using: .png, properties: [:])!.write(to: url)
    print("\(image.width) px  \(relativePath)")
}

for density in densities {
    let side = Int((logoDp * density.scale).rounded())
    let logo = rounded(resample(master, side: side), radius: CGFloat(cornerDp * density.scale))
    write(logo, to: "shared/src/commonMain/composeResources/drawable-\(density.qualifier)/app_logo_rounded.png")
    write(logo, to: "androidApp/src/main/res/drawable-\(density.qualifier)/splash_logo.png")
    if let suffix = density.iosSuffix {
        write(logo, to: "iosApp/iosApp/Assets.xcassets/LaunchLogo.imageset/LaunchLogo\(suffix).png")
    }
}
