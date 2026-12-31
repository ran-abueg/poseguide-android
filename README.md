<img src="docs/0.10/Launcher.png" width="78" alt="PoseGuide icon">

# PoseGuide 1.1.0

A free Android camera with 112 mannequin guides, offline pose matching and hands-free capture. Built with Kotlin, Compose, CameraX and MediaPipe. The GitHub download is a debug build for testing.

## Try it

[Download Pose Guide.apk for Android 8+](https://raw.githubusercontent.com/ran-abueg/poseguide-android/downloads/Pose%20Guide.apk)

Open the download to install **PoseGuide 1.1.0** (build 15). If you have PoseGuide 1.0.0 or PoseGuide Preview 0.8.0 through 0.11.0, choose **Update** to keep your albums and settings. Version 0.7.0 uses a different signing key and remains a separate installation.

Use the half-filled circle in the Library toolbar to choose **System**, **Light** or **Dark**. The app remembers your choice. The viewfinder keeps white controls and yellow highlights for contrast. Tap the photo icon next to the heart to open your gallery directly from the library.

The camera follows device orientation by default. To hold the current orientation, tap the sliders in the camera and enable **Lock rotation**. The preference is remembered. Each time the camera reopens with the lock enabled, it uses the current screen orientation. The separate padlock beside **Guide** controls guide placement. The library expands from two columns to three at 600 dp and four at 800 dp. The app uses the available lens on single-camera devices and disables lens switching.

1. Tap a collection or slide along the collection bar and release. Pick any pose. The Female and Male filters are just collections. Allow camera access and, on Android 8–9, storage access to save photos.
2. Prop up the phone upright or on its side. Tap the circular arrows to change lenses, tap the preview to focus and use the zoom presets to change magnification.
3. For full-body poses, keep shoulders, wrists and ankles visible. For close-ups, frame your face and shoulders and include the hand if shown. Directions refer to the sides of the screen. Tap the sliders at the end of the camera toolbar to adjust guide opacity, lock the guide or favorite a pose.
4. Tap the shutter to save a clean photo to the gallery. The saved image shrinks into the lower-left thumbnail. Tap it to open the photo grid. Tap a photo for full-screen review, then swipe between shots. Back returns to the grid and then to the camera. Tap the timer to cycle through off, 3, 5 and 10 seconds. Tap the shutter during countdown to cancel.
5. For hands-free capture, tap the target icon next to the sliders to turn on Auto. Hold a match of at least 90% for 1.5 seconds to start a three-second countdown. Losing alignment cancels that countdown. Turn Auto off to disarm it.

## Organize photos

- **Photos** starts with four columns grouped by capture day. Pinch inward to fit more photos or spread two fingers to make them larger. The grid supports two columns up to a width-dependent maximum of 12. The sliders button also changes thumbnail size, resets to four columns or reverses the sort order.
- **Long-press** a thumbnail, then tap more photos or choose **Select all**. Share the selection through Android, add it to a new or existing album, or delete it. Confirming **Delete** permanently removes the original device files, including from all PoseGuide albums.
- **Albums** are saved locally in PoseGuide. Adding photos opens the destination album. Tap the back arrow to see all albums. Tap an album cover or its title to reopen it. Adding photos creates references without copying files. Removing app data clears these album lists. Search matches album names and dates, including Today and Yesterday.

## Studio

Open a photo in the gallery or an album and tap **Studio**. The editor starts in Crop. Hold the split-image icon beside **Save copy** to compare with the original. Release to return to the edit. Use the curved arrows to undo or redo a change. The three-dot menu can reset the whole edit or toggle a crop grid.

Slide the ruler under the gold marker for a precise adjustment. Double-tap the ruler to return to the default. Swipe the tool cards to see more options.

- **AI** uses the bundled MediaPipe model to detect up to four people. Relight brightens or darkens the detected people. Background changes color and contrast outside the detected silhouettes. If detection fails, use Adjust. The Erase brush fills small distractions from surrounding colors. It works best on plain surfaces and can blur complex textures.
- **Crop** lets you drag a corner, move a selection, pinch to change its size or choose an aspect ratio. Flip, turn 90°, straighten, or adjust horizontal and vertical perspective. Auto estimates a horizon using strong edges in the photo.
- **Adjust** controls exposure, brightness, contrast, highlights, shadows, saturation, temperature and sharpness.
- **Filter** previews Golden Hour, Film, Soft Flash, Cinema and Noir on your photo. Choose a look, then set its intensity with the ruler.
- **Watermark** adds custom text, a date, available camera metadata or the PoseGuide name. Drag on the photo to position the watermark. Date and camera options depend on the information stored with the photo.
- **Markup** includes a pen, text, circles, rectangles and a blur brush. Choose a color and size, then draw on the photo or tap to add text. Blur is a visual effect and may leave sensitive details recognizable.

**Save copy** adds a separate JPEG to Photos and, when editing inside an album, to that album. The original remains untouched. Edits use local color and lighting effects. They do not generate new scenery or upload your photos. The maximum source resolution for editing has a long edge of 2048, 3072 or 4096 pixels depending on available app memory. Cropping reduces the saved dimensions.

## Burst and Best Take

In camera settings, turn on **Burst · 5**. Tap the shutter once, use the timer or enable Auto. Keep your pose while the counter advances. PoseGuide saves five individual images in sequence. Timing depends on the camera and lighting. The setting resets when you leave the camera.

A gold star marks the strongest pose match when the tracker has fresh, distinct readings for at least two shots. Open the photo to see its score. This estimates pose alignment around shutter time. It does not assess sharpness, smiles or closed eyes.

<img src="docs/0.11/GalleryGrid.jpg" width="230" alt="Gold star on the best match in a burst"> <img src="docs/0.11/BestTake.jpg" width="230" alt="Best Take with the pose match percentage">

## Frame a shot

- Slide along the toolbar and release over the desired action. In landscape, slide vertically. The icons and their touch areas rotate together, even if the display stays in portrait.
- Tap a zoom preset or slide right to zoom in and left to zoom out. The preview changes as you drag. Press and hold the zoom bar for a finer scale, then slide across the dial and release. The available range depends on your camera.
- Tap or slide across the ratio and grid controls to select a setting.
- Tap the ratio or the sliders icon to open settings. Choose **1:1**, **3:4**, **9:16** or **Full**. Turning the phone sideways automatically changes 3:4 to 4:3 and 9:16 to 16:9. Square stays square and Full uses the available viewfinder in either orientation. Full is the default for new installations and replaces the old Wide preference.
- The area outside the chosen frame is black. Photos exclude those margins, the grid, instructions, level, controls and guide.
- In settings, choose **Off**, **Rule of thirds** or **Golden ratio**. Changes take effect immediately. Tap the checkmark at the top right of the panel, tap outside it or use Android Back to close it.
- **Level** uses gravity or the accelerometer when available. The horizon line turns yellow when horizontal. Align the moving cross with the center mark until it turns yellow to square up the phone. Near a tabletop, only the cross is shown. Turn the level off in the sliders panel to hide both marks.
- Drag anywhere on the preview to position the guide. Pinch with two fingers to resize it. Pose matching follows the adjusted guide. Keep its joints in view for automatic capture.
- Tap the lock beside **Guide** to hold the guide steady and pinch to zoom the camera. Tap it again to edit. The curved arrow beside the percentage resets and unlocks the guide.
- Tap the tip at the top to hide it. Tap the information button on the right to show the centered instruction again. Live alignment feedback stays visible. The app remembers the tip setting, ratio and grid between sessions.

## Browse and capture

The library contains 96 solo, 12 duo and 4 group guides. Tap **Duo** for Couple, Besties or Bros. [New poses](docs/0.11/Pairs.png) include Close to You, First Dance, Flying High, Heart to Heart, Fist Bump and To the Sky. Tap **Group** for three or four people. The stacks beside zoom show the previous and next guides in your filtered results. Tap one to switch. Mirror flips the guide and matching points.

Tap **Props** and choose Handbag, Phone or Umbrella. Twelve guides include objects, with a recommended camera angle on each card. Try Street Tote or Archway Walk for extra headroom. Move the camera to the suggested height yourself. Reset restores the current guide’s suggested composition.

Tap **Close-up** to match a portrait using shoulders, nose and, where shown, wrist position. The app does not score facial expressions, finger shapes, accessories or camera tilt. For a mirror selfie with the phone in the photo, point the back camera at a mirror.

Tap the lightning bolt and choose **Torch** for continuous light. It stays on between shots and switches to the active lens when you flip cameras. If the front camera lacks a usable LED, **Screen torch** lights a bright white border and temporarily increases display brightness. Only the preview has this border. Choose **Off** to stop. Pausing the app or opening the gallery suspends the light. Leaving the camera turns it off.

For a single flash per photo, choose **Auto**, **Flash on** or **Screen flash**, depending on the selected camera. A rear camera without a flash leaves the control disabled.

No account, ads or server. Frames are analyzed locally. Photos go to the system gallery, where the phone's own backup settings apply. The in-app viewer reads timestamped PoseGuide JPEGs directly from MediaStore, restricted to Pictures/PoseGuide on Android 10+. It does not request broad media permissions. Photos from a different installation may be inaccessible.

## Develop

Use JDK 17, Android SDK 35 and build tools 35.0.0. Open the root in Android Studio or set ANDROID_HOME and run

    ./gradlew testDebugUnitTest assembleDebug

Use `./gradlew -PposePreview testDebugUnitTest assembleDebug` to build the GitHub download. This keeps the existing Android application ID `guide.pose.preview` so users can update in place. Android requires the same signing key to install over an existing copy. Standard builds retain the original package ID.

The first build needs an internet connection. Output is in app/build/outputs/apk/debug/app-debug.apk. Keep signing keys and local.properties out of Git.

CameraX uses the preview viewport for image analysis and photo capture. Framing.kt maps the adjustable guide and tracked points between the current crop and reference space. Pose.kt defines guide geometry and compares limb direction and joint displacement in preview coordinates. Tracker.kt analyzes cropped, upright frames on a worker thread and maps mirrored landmarks. Guide.kt draws the silhouettes separately from the camera output.

The bundled [Inter typeface](https://github.com/rsms/inter) uses the [SIL Open Font License](app/src/main/assets/Inter-OFL.txt).

The bundled [Pose Landmarker Lite model](https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_lite/float16/1/pose_landmarker_lite.task) comes from [Google MediaPipe](https://ai.google.dev/edge/mediapipe/solutions/vision/pose_landmarker). The 112 generated mannequin illustrations use manually annotated joints. The build removes translucent matte pixels before packaging each guide, preserving the original landmarks. The generated garden scene is used only for UI tests.

## Device checks before release

Check framing against saved photos at all four ratios in both orientations on both lenses. Verify burst timing, torch and brightness recovery on both lenses, rotation lock, Studio export, hardware and selfie flash, front and rear framing, mirrored directions, permission denial, background/resume, timer cancellation, low light, gallery output and airplane mode. Scores are approximate and need calibration across body types and devices. In duo and group modes the app requests two to four poses from MediaPipe. It sorts people by hip position from screen left to right and compares shoulder, hip and ankle centers and visible wrists. The lowest match determines the score. Missing subjects block automatic capture. Test on a real device with different arrangements, overlapping limbs and in low light. Detection can be slower with more people, and overlapping figures can affect tracking. Debug builds are for testing.

## Screenshots

These Android UI tests use a simulated camera background and level readings. The gallery examples use local test images made from the guide illustrations.

<img src="docs/0.10/Library.jpg" width="230" alt="Light library"> <img src="docs/0.10/LibraryDark.jpg" width="230" alt="Dark library"> <img src="docs/0.11/Duo.jpg" width="230" alt="Duo collection">

<img src="docs/0.10/Square.jpg" width="230" alt="Square camera with black margins"> <img src="docs/0.10/ZoomDial.jpg" width="230" alt="Fine zoom controls"> <img src="docs/0.11/Framing.jpg" width="230" alt="Camera settings">

<img src="docs/0.11/CaptureSettings.jpg" width="230" alt="Rotation lock and five-shot burst"> <img src="docs/0.11/Lighting.jpg" width="230" alt="Selfie lighting options"> <img src="docs/0.11/ScreenLight.jpg" width="230" alt="Heart to Heart with screen torch">

<img src="docs/0.11/GalleryLight.jpg" width="230" alt="Photo gallery"> <img src="docs/0.10/AlbumList.jpg" width="230" alt="Saved albums"> <img src="docs/0.10/InsideAlbum.jpg" width="230" alt="Three photos in the Weekend test album">

<img src="docs/1.1/Studio.jpg" width="230" alt="Crop with precise rotation"> <img src="docs/1.1/StudioAdjust.jpg" width="230" alt="Brightness adjustment"> <img src="docs/1.1/StudioFilter.jpg" width="230" alt="Golden Hour filter">

<img src="docs/1.1/StudioOriginal.jpg" width="230" alt="Comparing with the original using the split-image icon"> <img src="docs/1.1/StudioWatermark.jpg" width="230" alt="Customizable watermark"> <img src="docs/1.1/StudioMarkup.jpg" width="230" alt="Markup pens and shapes">

<img src="docs/1.1/StudioLandscape.jpg" width="710" alt="Landscape Studio with controls on the right">

<img src="docs/0.10/Landscape.jpg" width="710" alt="Landscape toolbar and shutter">

### Earlier builds

<img src="docs/0.9/GalleryGrid.jpg" width="230" alt="Four-column photo timeline"> <img src="docs/0.9/GallerySelection.jpg" width="230" alt="Share, add to album or delete selected photos"> <img src="docs/0.9/GalleryDetail.jpg" width="230" alt="Single photo viewer">

<img src="docs/0.8/Library.jpg" width="230" alt="Pose library"> <img src="docs/0.8/StreetTote.jpg" width="230" alt="Camera with next and previous guides"> <img src="docs/0.8/Review.jpg" width="230" alt="In-app photo review">

<img src="docs/0.8/Landscape.jpg" width="710" alt="Landscape toolbar and shutter">

The following examples show the previous controls. The tablet examples use an 800 × 1280 dp display.

<img src="docs/Duo.png" width="285" alt="Duo poses"> <img src="docs/Group.png" width="285" alt="Group poses">

<img src="docs/DuoCamera.png" width="235" alt="Two-person guide"> <img src="docs/TrioCamera.png" width="235" alt="Three-person guide with tilted phone"> <img src="docs/GroupCamera.png" width="235" alt="Four-person guide">

<img src="docs/Props.png" width="280" alt="Filter by accessory"> <img src="docs/Portrait.png" width="280" alt="Close-up pose collection">

<img src="docs/StreetTote.png" width="235" alt="Street Tote"> <img src="docs/FirstRain.png" width="235" alt="Umbrella guide"> <img src="docs/SoftSmile.png" width="235" alt="Portrait framing">

[Accessory artwork](docs/Accessories.png) · [New full-body poses](docs/Daily.png) · [Close-up artwork](docs/Portraits.png)

<img src="docs/Tablet.png" width="340" alt="Tablet pose library"> <img src="docs/TabletCamera.png" width="340" alt="Side Push on a simulated tablet">

[Check the eight cleaned guides on black and white backgrounds](docs/CleanGuides.png)

<img src="docs/Library.png" width="300" alt="Pose library"> <img src="docs/RailLean.png" width="300" alt="Rail Lean with a simulated background">

<img src="docs/Sitting.png" width="300" alt="Sitting poses"> <img src="docs/Leaning.png" width="300" alt="Leaning poses">

<img src="docs/Framing.png" width="300" alt="Framing options and rule of thirds"> <img src="docs/Square.png" width="300" alt="Repositioned guide with golden ratio grid and hidden tip">

<img src="docs/Tall.png" width="230" alt="Tall crop"> <img src="docs/Full.png" width="230" alt="Full crop">

<img src="docs/Landscape.png" width="640" alt="Landscape 16:9 with the info button on the right">

<img src="docs/LandscapeSettings.png" width="640" alt="Landscape camera settings">

<img src="docs/LandscapeFull.png" width="640" alt="Full landscape preview with centered instructions">
