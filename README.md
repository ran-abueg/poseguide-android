# Pose Guide 0.5.0

A free portrait camera with 96 mannequin guides, offline pose matching and hands-free capture. Built with Kotlin, Compose, CameraX and MediaPipe. This is a debug prototype.

## Try it

Download [Pose Guide.apk](https://raw.githubusercontent.com/ran-abueg/poseguide-android/downloads/Pose%20Guide.apk) for Android 8 or newer. This is a debug build. Open the file and allow installation from the download app if prompted. Alternatively use `adb install -r "Pose Guide.apk"` with a connected phone.

The app uses portrait orientation on phones and tablets. The library expands from two columns to three at 600 dp and four at 800 dp. The app uses the available lens on single-camera devices and disables lens switching.

1. Pick any pose. The Female and Male filters are just collections. Allow camera access and, on Android 8–9, storage access to save photos.
2. Prop up the phone vertically. Tap the circular arrows to change lenses, tap the preview to focus and use the zoom presets to change magnification.
3. For full-body poses, keep shoulders, wrists and ankles visible. For close-ups, frame your face and shoulders and include the hand if shown. Directions refer to the sides of the screen. Adjust Guide to change opacity.
4. Tap the shutter to save a clean photo to the gallery. Tap the timer to cycle through off, 3, 5 and 10 seconds. Tap the shutter during countdown to cancel.
5. For one hands-free photo, turn on Auto. Hold a match of at least 90% for 1.5 seconds to start a three-second countdown. Losing alignment cancels that countdown. Turn Auto off to disarm it.

## Frame a shot

- Tap **3:4** in the top bar. Pick **1:1**, **3:4**, **9:16**, **Full** (the screen aspect ratio) or **Wide** (a horizontal 16:9 crop). Keep the phone upright. This badge always shows the current format.
- In that panel, choose **Off**, **Rule of thirds** or **Golden ratio** and tap **Done**. The grid, instructions and guide only appear in the preview.
- Drag anywhere on the preview to position the guide. Pinch with two fingers to resize it. Pose matching follows the adjusted guide. Keep its joints in view for automatic capture.
- Tap the lock beside **Guide** to hold the guide steady and pinch to zoom the camera. Tap it again to edit. The curved arrow beside the percentage resets and unlocks the guide.
- Tap the tip at the top to hide it. Tap the down arrow to show it again. Live alignment feedback stays visible. The app remembers the tip setting, ratio and grid between sessions.

## Browse and capture

Use the search button or swipe the category row to find 22 sitting, 21 leaning, 24 standing, 13 floor, 10 walking and 6 close-up poses. The Female collection has 53 guides and Male has 43. The arrows next to the pose title cycle through your results. Mirror flips the guide and matching points.

Tap **Props** and choose Handbag, Phone or Umbrella. Twelve guides include objects, with a recommended camera angle on each card. Try Street Tote or Archway Walk for extra headroom. Move the camera to the suggested height yourself. Reset restores the current guide’s suggested composition.

Tap **Close-up** to match a portrait using shoulders, nose and, where shown, wrist position. The app does not score facial expressions, finger shapes, accessories or camera tilt. For a mirror selfie with the phone in the photo, point the back camera at a mirror.

Tap the lightning bolt for flash. Each lens starts with flash off. Hardware flash offers Auto and On. Selfie cameras without a flash use the phone screen when Screen is selected. Rear cameras without a flash leave the control disabled.

No account, ads or server. Frames are analyzed locally. Photos go to the system gallery, where the phone's own backup settings apply.

## Develop

Use JDK 17, Android SDK 35 and build tools 35.0.0. Open the root in Android Studio or set ANDROID_HOME and run

    ./gradlew testDebugUnitTest assembleDebug

The first build needs an internet connection. Output is in app/build/outputs/apk/debug/app-debug.apk. Keep signing keys and local.properties out of Git.

CameraX uses the preview viewport for image analysis and photo capture. Framing.kt maps the adjustable guide and tracked points between the current crop and reference space. Pose.kt defines guide geometry and compares limb direction and joint displacement in preview coordinates. Tracker.kt analyzes cropped, upright frames on a worker thread and maps mirrored landmarks. Guide.kt draws the silhouettes separately from the camera output.

The bundled [Pose Landmarker Lite model](https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_lite/float16/1/pose_landmarker_lite.task) comes from [Google MediaPipe](https://ai.google.dev/edge/mediapipe/solutions/vision/pose_landmarker). The 96 generated mannequin illustrations use manually annotated joints. The build removes translucent matte pixels before packaging each guide, preserving the original landmarks. The generated garden scene is used only by the screenshot test.

## Device checks before release

Check framing against saved photos at all five ratios on both lenses. Verify hardware and selfie flash, front and rear framing, mirrored directions, permission denial, background/resume, timer cancellation, low light, gallery output and airplane mode. Scores are approximate and need calibration across body types and devices. Only one subject is supported. Occlusion in seated and folded poses can affect tracking. Debug builds are for testing.

## Screenshots

Android UI test renders. The camera examples use a simulated camera background. The tablet examples use an 800 × 1280 dp display.

<img src="docs/Props.png" width="280" alt="Filter by accessory"> <img src="docs/Portrait.png" width="280" alt="Close-up pose collection">

<img src="docs/StreetTote.png" width="235" alt="Street Tote"> <img src="docs/FirstRain.png" width="235" alt="Umbrella guide"> <img src="docs/SoftSmile.png" width="235" alt="Portrait framing">

[Accessory artwork](docs/Accessories.png) · [New full-body poses](docs/Daily.png) · [Close-up artwork](docs/Portraits.png)

<img src="docs/Tablet.png" width="340" alt="Tablet pose library"> <img src="docs/TabletCamera.png" width="340" alt="Side Push on a simulated tablet">

[Check the eight cleaned guides on black and white backgrounds](docs/CleanGuides.png)

<img src="docs/Library.png" width="300" alt="Pose library"> <img src="docs/RailLean.png" width="300" alt="Rail Lean with a simulated background">

<img src="docs/Sitting.png" width="300" alt="Sitting poses"> <img src="docs/Leaning.png" width="300" alt="Leaning poses">

<img src="docs/Framing.png" width="300" alt="Framing options and rule of thirds"> <img src="docs/Square.png" width="300" alt="Repositioned guide with golden ratio grid and hidden tip">

<img src="docs/Tall.png" width="230" alt="Tall crop"> <img src="docs/Full.png" width="230" alt="Full crop"> <img src="docs/Wide.png" width="230" alt="Wide crop">
