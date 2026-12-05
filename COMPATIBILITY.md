# Compatibility and failure analysis

The Galaxy Watch8 Classic used for testing reports model SM-L500, Android API 37, and a 438 × 438 physical display. This project declares WFF v4 and a minimum API of 36. Google documents WFF v4 support on Wear OS 6 and newer. Other devices and firmware builds need independent testing.

## Original APK

On activation, Astro 1.0.01.2003 threw a fatal main-thread `NoSuchMethodError` for `SemSensorManager.isAvailable(int)`. The stack passed through `ModelSensor` and `AstroComplicationCompass`. The wallpaper service died and Wear OS retried initialization. The resource-only WFF package removes the dependency on that Samsung sensor API. No system files or settings were changed to bypass it.

## WFF limitations

Google's documented WFF data sources expose moon age and weather day/night state. They do not expose the exact sunrise or sunset timestamps or magnetic azimuth needed by the original algorithms. The face therefore offers the original sky artwork as a manual choice and displays the original compass no-data state. The moon uses the platform's discrete lunar age and can disagree with Samsung at phase boundaries. Solar tracking would require a source of actual solar data beyond this resource-only package.

- [WFF platform requirements](https://developer.android.com/training/wearables/wff)
- [WFF data sources](https://developer.android.com/reference/wear-os/wff/common/attributes/source-type)


## Validation

- Gradle release build succeeded.
- Google WFF validator v1.7.0 passed the v4 scene. Google's memory-footprint tool passed the packaged face.
- Android Build-Tools verified the independent APK signature. The delivered APK contains no DEX.
- ADB installed the signed build on the SM-L500. System logs identified the package as active in the declarative runtime. Two live screenshots showed the second hand at different angles.
- Ambient operation and all four editor selections still need on-watch verification.

## Version 0.2

- The ambient artwork sits beneath the interactive sky and stays in the ambient render tree. The ambient scene uses the original plate and hour/minute hand art, with the interactive shade, shadows, second hand, and subdials hidden.
- The Samsung runtime reported successful analog AOD offload. One observed black-screen event followed an off-body sensor event and an explicit system command to switch the panel off. This trace does not establish what happened during the initial report.
- Dedicated tap actions launch the device calendar and the installed Samsung Compass app. The compass dial itself remains in its original no-data state.
- The user verified all four manual sky choices on the Watch8 Classic.
- A live compass dial and location-aware solar events require an external data source. The built-in sunrise/sunset complication supplies a formatted time for display and does not expose both event timestamps as reusable scene expressions.

During the on-wrist 0.2 test, the user saw the dial once and then observed further black-screen timeouts. The captured trace showed the detector switch from on-body to off-body and the ambient service request the panel turn off. Sustained AOD remains unresolved. The next diagnostic comparison is an identical timeout with a stock face while monitoring the same off-body events.

### Stock-face control test

Both Sporty Classic variants reproduced the blackout with AOD enabled. Logcat showed `Early exit timeout, reason=offbody`, followed by the ambient service setting the display to `OFF` with each stock face active. This identifies a watch-level off-body policy for the reproduced blackout. The logs do not establish why the watch reported off-body.

## Version 0.3 solar validation

Automatic (Amman) uses central Amman coordinates (31.9539° N, 35.9106° E), the watch's local day and UTC offset, and the NOAA general solar position approximation. Evaluating the generated WFF conditions for December 4, 2026 produced switches near 07:22 and 17:33, within about two minutes of the published local times. Terrain and atmospheric conditions can shift observations. The marker follows Samsung's vertical path rather than displaying solar azimuth.

Gradle, the WFF validator, signature verification, and the memory-footprint test passed. ADB installed the signed update on the Watch8 Classic, which reported Asia/Amman. The install happened at night. Daytime marker movement and solar transitions have not yet been observed on hardware.

Live magnetic heading remains unavailable in the resource-only WFF scene. Immediate third-party complication updates require a privileged permission. The original compass no-data image and the Samsung Compass launch action remain in the build.

- [NOAA solar calculation](https://gml.noaa.gov/grad/solcalc/solareqns.PDF)
- [Published Amman solar times](https://www.timeanddate.com/astronomy/jordan/amman)
- [Complication update permissions](https://developer.android.com/reference/androidx/wear/watchface/complications/datasource/ComplicationDataSourceService)

## Version 0.3.1 on-watch checks

Samsung's editor rejected 438 × 438 option thumbnails because this watch limits them to 400 × 400. The corrected build uses separate 360 × 360 option icons and still uses the 438 × 438 sky artwork for rendering. ADB confirmed version 0.3.1, opened Customize, scrolled through five sky options, and captured Automatic (Amman) showing the sunrise preview and the moving-sun artwork. This is an editor-time preview. It does not establish a complete live daylight cycle.

## Version 0.4

- Automatic (Amman) now animates incoming and outgoing sky opacity over one second with linear interpolation, matching the original Samsung animation duration and curve. WFF uses a fixed layer order. Samsung's preview-to-live hand animation and the custom tap pulse before app launch remain unported.
- The signed resource-only build passed WFF XML validation, package signature verification, and Google's memory-footprint test. ADB installed it and captured the night scene running on the Watch8 Classic. The test occurred outside a solar transition, so the full crossfade was not observed on hardware.
- An ADB tap on the right dial launched Samsung Compass. On this watch, the app opened its location-check screen. ADB package inspection identified a barometer provider and found no compass-heading provider exposed by that app. WFF has no magnetic heading data source, and immediate complication sampling requires a privileged permission. The dial retains the original no-data art.

## Version 0.5.1 on-watch test

Both signed APKs installed on the Watch8 Classic. The WFF v4 validator and memory footprint check passed. During an ADB-started compass session, device logs reported delivered headings of 359°, 23°, and 305° roughly two seconds apart. The screenshot shows the fixed red marker and rotated north markings. Updates use ordinary requested complication refreshes. Other firmware may deliver them more slowly. Samples expire after eight seconds to avoid presenting old headings as live. The separate app stops sampling automatically at 90 seconds.

The original pulse timeline grows a 7%-opacity circle for 200 ms, holds 50 ms, then fades for 200 ms. The port uses a 30 FPS image sequence with the recovered cubic Bézier curve. The hardware test confirmed Calendar launches through the animated tap target. It did not establish that the entire pulse is visible before the app takes focus. The 300/500 ms legacy preview-to-live hand animation remains unsupported by the public WFF analog-clock lifecycle.

## Version 0.5.2 tap timing

Both taps now open a translucent companion window. That window draws the pulse and launches the destination only after 450 ms from the first pulse frame. ADB captured the face beneath the pulse and confirmed the Calendar launch after 452 ms with 23 draw calls, and Compass after 451 ms with 28 draw calls. Draw call counts are instrumented callbacks and do not imply that every frame was presented. The watch face itself may stop updating while the translucent activity has focus.

## Companion 0.1.4

The companion now starts its destination on the next main-thread turn after the first pulse frame and requests a simultaneous 450 ms crossfade. It no longer waits for the pulse to complete. On the first overlap build, Calendar launch was requested 24 ms after the first pulse frame and Calendar was already fully visible in the capture about 280 ms after the ADB tap. The system can cover the pulse early. Version 0.1.4 removes the destination no-history flag so the destination retains normal back behavior.

The tested Watch8 Classic reported a single 60 Hz display mode at 438 × 438. Pulse drawing is already scheduled on display vsync. The app drawer capture showed Samsung System UI in focus with a black background. An attempted stock-face comparison did not complete after the watch locked, so this test does not establish whether the drawer differs by face.

### Completed app drawer control test

ADB captured Samsung's app drawer with Astro Traditional Remastered active, then repeated the same swipe with Sporty Classic active. The two 438 × 438 screenshots have the same SHA-256 digest. Samsung System UI owned the foreground window, and the stock wallpaper service remained registered while the app drawer was visible. The tested device and Samsung's documented settings offered no supported control to use the current face as the drawer background. Samsung's Reduce transparency and blur accessibility option reduces menu effects rather than enabling the watch face as a background. No settings or system files were modified.

- [Samsung watch accessibility settings](https://www.samsung.com/us/support/answer/ANS10002952/)
- [WFF Scene scope](https://developer.android.com/reference/wear-os/wff/scene)

## Compass companion 0.1.5

The 90-second session requests heading updates at intervals of at least 200 ms when the heading has changed by 0.75° or more. It uses the shortest difference across magnetic north and keeps approximately two-second refreshes while stationary. Wear OS controls when requests reach the watch face. The provider update interval is separate from the display refresh rate.

During the on-watch v0.1.5 wrist-turn test, a continuous burst of heading deliveries arrived roughly every 240 ms. Several samples crossed magnetic north while continuing to update. This is approximately four new sensor headings per second on the tested firmware. WFF's 60 Hz screen refresh does not supply 60 independent heading samples.

## Compass smoothing in face 0.5.3 and companion 0.1.6

The dial requests 220 ms linear interpolation at 60 fps between heading samples. The companion publishes a continuous angle using the shortest signed step across north. ADB recorded 354.77° followed by 363.79° (displayed as 4°), a forward turn of 9.02°. Arithmetic checks covered the reverse direction and 359°/0° crossings. ADB screen recording captured intermediate dial positions, and the user observed smoother motion. The recording was approximately 30 fps and does not verify on-panel 60 fps or the visible direction of every crossing. The WFF validator and packaged memory check passed, and both signed updates installed on the Watch8 Classic.

## Version 0.5.4 preview and locked compass

The original Samsung preview clock is 10:08:30, with an alternate seconds position in one preview mode. The WFF metadata now sets 10:08:30 for the preview. The original hand transition starts on a Samsung preview-mode callback and uses separate preview and live time models with a 500 ms interpolation when returning to live. Public WFF has static preview-time metadata and ambient transitions, but no native picker-exit event or simultaneous preview/live clock values for this animation. The hand sweep remains unported.

In an initial trace, the compass service ended and emitted no-data before the watch locked. In a separate fresh-session control, Keyguard became visible while heading samples continued to reach the renderer. The watch later showed Samsung's digital lock screen over the face. The companion does not mark the heading hidden on lock. A lock screen that is covering the face cannot display its WFF compass dial. Keep device security intact. The sensor session still lasts 90 seconds.

- [WFF preview metadata](https://developer.android.com/reference/wear-os/wff/metadata)
- [Complication display policy](https://developer.android.com/reference/androidx/wear/watchface/complications/data/ComplicationDisplayPolicies)

### Compass follow-up

On v0.5.4 the companion delivered changing headings and screenshots showed the north markings in different positions. At startup and across north, readings continued to reach WFF. The red marker stays fixed by design, as in the original Samsung code. The ambient screenshot showed the intended AOD layer with the compass hidden. The interactive dial requires a live compass session.

### Locked dial redraw test

During a fresh session, ADB captured the interactive face with Samsung's lock icon. The second hand advanced between captures, but the N and tick marks stayed at the same angles. The provider and WFF intake logs recorded changing headings during the same interval, including 289°, 321°, and 337°. This reproduces a lock-state issue in applying the heading to the drawn complication, rather than a stationary sensor or a fully frozen face. The public complication policy already defaults to ALWAYS_DISPLAY and controls visibility, not update behavior under Keyguard. No public WFF setting was found to force a complication transform to update in this state. No build or lock setting was changed during the test.

## Version 0.5.7

- Restores the original low-power analog hand sizing. Samsung's offload layout adds 12 physical pixels in each dimension after scaling. The rebuilt Watch8 Classic ambient bitmaps are 63 × 450, and ADB captured the rendered analog AOD with both enlarged hands.
- The lunar dial now advances continuously between published UTC new moon, first quarter, full moon, and last quarter events. The original dial uses the same 45-degree-per-quarter mapping. The offline event table covers December 20, 2025 through December 31, 2030, with Wear OS's built-in lunar position outside the table. The bundled event data comes from [Fred Espenak’s AstroPixels tables](https://www.astropixels.com/ephemeris/phasescat/phases2001.html).
- Gradle, WFF v4 validation, APK signing, and memory-footprint checks passed. A local check verified all 249 lunar segment start and midpoint angles and the fallback branch. ADB installed the signed package and confirmed active and ambient rendering.
- Samsung logs show the charger can initiate an ambient exit and take over the display. The renderer also reported a time-dependent node could not be hardware-offloaded. This warning is present in older build logs and the revised Astro analog AOD still rendered. The transient black digital clock at charger handoff was not captured in this test.

## Direct dial compass in face 0.6 and companion 0.2.2

One tap toggles the live compass, and there is no session timer. The companion unregisters its rotation sensor and clears its last heading when the display sleeps or Android reports the device locked. Screen-on and unlock events re-enable sampling while the toggle is armed. At rest, fresh values are sent about every two seconds. During motion, updates are limited to five requests per second, with WFF interpolation between deliveries. Turn it off from the dial or notification to stop the service.

On this watch, Samsung can invoke both the face tap and complication tap for a single gesture. The companion filters the duplicate to avoid toggling back off. ADB measured approximately 21–31 MiB proportional memory (PSS) for the companion across the short active/paused test. This is a point-in-time footprint, not a battery drain estimate. No idle sensor sampling was observed after screen timeout while the foreground service remained armed.


The final on-watch test enabled the compass at 04:17:15. The same process stopped sampling at 04:17:47 and automatically re-registered the rotation sensor at 04:18:33 after the user unlocked without touching the dial. The runtime then received changing headings and sampling paused again at 04:18:47. The watch remained enabled for more than 90 seconds. The dozing companion measured about 21 MiB PSS in one sample. These short tests do not establish daily battery impact.

### Native picker sweep experiment

A separately signed WFF test package replaced the live native hand group with six image layers and 500 ms angle transforms, while retaining the original preview time. ADB recorded an actual selection of the test face in Samsung's picker. The preview showed 10:08:30, but the first clearly visible live hands were already at the current angles. The hour and minute hands held those angles during the picker zoom. Samsung's log also reported the picker hand animation path as unsupported for the WFF instance. This experiment did not recover the original sweep and was not merged into the production face. A companion cannot receive the tested picker's package-targeted animation event through a public API.

## Version 0.6.1

The active sky and the two hand groups now use eased crossfades across the full Wear OS ambient transition window. The subdials and seconds fade over shorter portions of the same transition. This changes the watch face's own layers and leaves the system lock and charger transitions unchanged.

ADB captured comparable wake/sleep sequences before and after the change. At a common 30 fps analysis cadence, the background previously switched in about one or two frames. The revised recording showed intermediate sky brightness over approximately 0.47 seconds entering ambient and 0.50 seconds leaving it. This verifies the transition envelope, not a sustained 60 fps presentation rate. The analog AOD and the interactive face both rendered. WFF validation, APK signing, and the memory-footprint check passed.

## Version 0.7.1 location compatibility

The WFF face receives solar events through a ranged-value complication timeline from Astro Compass. Existing installs can assign the provider in the editor. The location mode uses the night artwork when schedule data is unavailable. Offline checks for December 4, 2026 returned about 07:20 sunrise and 17:32 sunset for Amman, and separate tests covered polar day and polar night. The hardware test took place at night.

## Companion navigation compatibility

The companion accepts standard Wear OS rotary events from physical and system touch bezels. It also supports ordinary touch scrolling and its own circular gesture on round displays. Verified input dispatch using ADB on Watch8 Classic. Other models and physical bezel detents were not directly tested. The signed companion still requires API 36, and the face requires WFF 4. Earlier Samsung platforms that do not meet these requirements are outside the supported range.

## Location refresh event limits

Android's MODE_CHANGED broadcast is registered-receiver only. The one-shot setting can react while the Astro process is alive and permission permits background location. No persistent listener service was added. The cached fix remains available for solar calculations between updates.

## Face 0.7.11 location option

The fixed Amman choice was removed. The sole Automatic choice uses the saved location via Astro Compass's ranged-value solar provider. The internal slot covers the full display, is not user-editable, supports `RANGED_VALUE EMPTY` to match its system fallback, defaults to the companion's provider, and supplies editor preview data when a location fix has been saved. The previous slot bounds clipped the solar scene to a small oval. Build 0.7.10 omitted the required `EMPTY` fallback and caused runtime restarts. On the Watch8 Classic, 0.7.11 loaded under the WFF runtime without that error; ADB captured the morning sunrise scene and sun marker at 11:28 Asia/Amman, with the provider logging schedule value 637532 (07:22 sunrise, 17:32 sunset). Eight seconds later, the watch entered doze and showed the analog AOD from the WFF face, with the runtime still active. Captures: [live Automatic sky](Astro-v0.7.11-ADB.png) and [analog AOD](Astro-v0.7.11-post-timeout.png).
