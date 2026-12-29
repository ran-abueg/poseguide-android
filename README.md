# PoseGuide 0.3.0

A free portrait camera with 70 mannequin guides, offline pose matching and hands-free capture. Built with Kotlin, Compose, CameraX and MediaPipe. This is a debug prototype.

## Try it

Install the debug APK on Android 8 or newer. Open the file and allow installation from the download app if prompted. Alternatively use `adb install -r app-debug.apk` with a connected phone.

1. Pick any pose. The Female and Male filters are just collections. Allow camera access and, on Android 8–9, storage access to save photos.
2. Prop up the phone vertically. Tap the circular arrows to change lenses, pinch the preview to zoom and tap to focus. Tapping 1× restores the standard zoom.
3. Follow the pose tip with shoulders, wrists and ankles visible. Directions refer to the sides of the screen. Adjust Guide to change opacity.
4. Tap the shutter to save a clean photo to the gallery. Tap the timer to cycle through off, 3, 5 and 10 seconds. Tap the shutter during countdown to cancel.
5. For one hands-free photo, turn on Auto. Hold a match of at least 90% for 1.5 seconds to start a three-second countdown. Losing alignment cancels that countdown. Turn Auto off to disarm it.

Use the search button or swipe the category row to find 20 sitting, 19 leaning, 15 standing, 11 floor and 5 walking poses. There are 35 in each collection. The arrows next to the pose title cycle through your results. Mirror flips the guide and matching points.

Tap the lightning bolt for flash. Each lens starts with flash off. Hardware flash offers Auto and On. Selfie cameras without a flash use the phone screen when Screen is selected. Rear cameras without a flash leave the control disabled.

No account, ads or server. Frames are analyzed locally. Photos go to the system gallery, where the phone's own backup settings apply.

## Develop

Use JDK 17, Android SDK 35 and build tools 35.0.0. Open the root in Android Studio or set ANDROID_HOME and run

    ./gradlew testDebugUnitTest assembleDebug

The first build needs an internet connection. Output is in app/build/outputs/apk/debug/app-debug.apk. Keep signing keys and local.properties out of Git.

Pose.kt defines guide geometry and compares limb direction and joint displacement in preview coordinates. Tracker.kt analyzes cropped, upright frames on a worker thread and maps mirrored landmarks. Guide.kt draws the silhouettes separately from the camera output.

The bundled [Pose Landmarker Lite model](https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_lite/float16/1/pose_landmarker_lite.task) comes from [Google MediaPipe](https://ai.google.dev/edge/mediapipe/solutions/vision/pose_landmarker). The 70 generated mannequin illustrations use manually annotated joints. The generated garden scene is used only by the screenshot test.

## Device checks before release

Verify hardware and selfie flash, front and rear framing, mirrored directions, permission denial, background/resume, timer cancellation, low light, gallery output and airplane mode. Scores are approximate and need calibration across body types and devices. Only one subject is supported. Occlusion in seated and folded poses can affect tracking. Debug builds are for testing.

## Screenshots

Android UI test renders. The Rail Lean example uses a simulated camera background.

<img src="docs/Library.png" width="300" alt="Pose library"> <img src="docs/RailLean.png" width="300" alt="Rail Lean with a simulated background">

<img src="docs/Sitting.png" width="300" alt="Sitting poses"> <img src="docs/Leaning.png" width="300" alt="Leaning poses">
