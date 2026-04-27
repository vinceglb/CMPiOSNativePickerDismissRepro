# CMP iOS Native Picker Dismiss Repro

Minimal Compose Multiplatform iOS project that presents a native `PHPickerViewController`
from Compose UI.

The repro compares three launch paths:

- `Launch picker from stable screen`: presents `PHPickerViewController` from normal Compose content.
- `Launch while closing sheet`: hides a Compose `ModalBottomSheet`, then immediately presents `PHPickerViewController`.
- `Launch after sheet is dismissed`: hides the sheet first, then presents `PHPickerViewController` from `LaunchedEffect` after the sheet state is closed.

## Version Matrix

Manual comparison with the same native `PHPickerViewController` code:

| Compose Multiplatform | `Launch while closing sheet` result |
| --- | --- |
| `1.9.3` | Native picker opens as expected. |
| `1.10.0` | Native picker does not open. |
| `1.10.3` | Native picker still does not open. |
| `1.11.0-beta03` | Native picker opens as expected again. |

This repro does not use FileKit. It presents `PHPickerViewController` directly
from Compose UI, so the behavior appears to be a Compose Multiplatform iOS
regression in the `1.10.x` stable line. The issue is reproducible with
`1.10.0` and `1.10.3`, but not with `1.9.3` or `1.11.0-beta03`.

The upstream question is whether this was intentionally fixed in
`1.11.0-beta03`, and whether the fix can be backported to the `1.10.x` stable
line.

## Manual Reproduction

1. Open `iosApp/iosApp.xcodeproj` in Xcode.
2. Run the `iosApp` scheme on an iOS simulator or device.
3. Tap `Launch picker from stable screen` and confirm the native photo picker stays visible.
4. Tap `Open Compose bottom sheet`.
5. Tap `Launch while closing sheet`.
6. Observe whether the native picker flashes and immediately disappears.
7. Repeat with `Launch after sheet is dismissed`.

Expected comparison on the affected version:

- Stable screen launch should work.
- Launching while the Compose sheet is closing fails with Compose Multiplatform `1.10.x`.
- Launching after the sheet is dismissed should work around the issue.

## Useful Commands

```bash
./gradlew :composeApp:compileKotlinIosSimulatorArm64
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'generic/platform=iOS Simulator' build
```
