# App Store Screenshots

Screenshots are captured **manually** on a simulator and dropped into
`iosApp/fastlane/screenshots/<lang>/`, then uploaded with fastlane.

## Why manual

There used to be a `screenshots` lane driven by `fastlane snapshot`, backed by a
`-screenshotMode` launch argument that made the app skip authentication, suppress ads and seed
fabricated records into Room. That machinery was compiled into the shipped iOS framework (the
`Platform.isDebugBinary` guard stopped it from *running* in release, but the code, the
Objective-C class `ScreenshotMode` and the `seedScreenshotDemoData` entry point were still
exported from the App Store binary).

App Review reads that as functionality deliberately concealed from the reviewer — first as
guideline 2.3.1(a), then as **guideline 5.6 (Developer Code of Conduct)**. It has been removed
in full and must not come back in any form: no launch arguments, no environment variables, no
build-flavour switch that changes what the app does or shows.

**Rule: the App Store binary contains exactly one code path, the one the user gets.**

## How to capture

1. Run the app on the required simulators (**iPhone 16 Pro Max** 6.9" and **iPad Pro 13"** M4 —
   App Store Connect scales the other sizes down).
2. Sign in with the demo account and populate real-looking data through the normal UI
   (licencias → guías → compras → tiradas).
3. Set the simulator language to `es-ES`, capture, then switch to `en-US` and repeat.
4. `⌘S` in the simulator saves a correctly-sized PNG to the desktop.
5. File them as `fastlane/screenshots/<es-ES|en-US>/<NN>-<screen>.png`.

## Upload

```bash
cd iosApp
bundle exec fastlane ios upload_store_assets   # metadata + whatever is in fastlane/screenshots/
```

The lane skips the screenshot upload automatically when the directory is empty, so it is safe to
run for a metadata-only change.
