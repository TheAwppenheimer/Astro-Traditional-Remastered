# Visual comparison

| Original Samsung APK picker artwork | Remastered running on the Galaxy Watch8 Classic |
| --- | --- |
| ![Original picker artwork](src/main/res/drawable-nodpi/astrolabe_watchface_preview.png) | ![Live ADB screenshot](Astro-Watch8.png) |

The original is the 480 × 480 preview bundled in Samsung's APK. The watch image is a 438 × 438 live capture at the device's current time and lunar age. The reference is static because applying the legacy face on this device crashes. The two images therefore cannot establish pixel parity at a matched time and compass state.

The live capture shows the original night sky, chart, hand artwork, and placement of the two subdials. The right subdial uses Samsung's original no-data artwork. The orange dot on the left edge is the watch's unread-notification indicator.


## Version 0.3.1 captures

| Resampled artwork on the watch | Automatic (Amman) in the editor |
| --- | --- |
| ![Live watch capture](Astro-Watch8-Resampled.png) | ![Automatic sunrise preview](Astro-Automatic-Editor.png) |

## Live compass

![Magnetic heading delivered by the companion](Astro-Live-Compass.png)

| Samsung picker preview at 10:08:30 | Astro showing the watch's current time after selection |
| --- | --- |
| ![Picker preview](Astro-Picker-Pose.png) | ![Live face](Astro-Picker-Live.png) |
