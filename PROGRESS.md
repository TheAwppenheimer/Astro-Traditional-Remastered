# Progress

| Feature | Status |
| --- | --- |
| Original asset verification | All 22 supplied ZIP images matched their original APK entries byte for byte. |
| Analog clock | WFF hour, minute, and sweeping second hands with Samsung's original hand bitmaps, shadow layers, pivots, and scaled geometry. |
| Hand animations | Continuous WFF sweep. Samsung's proprietary picker and startup animations remain unported. |
| Sky artwork | Original assets, graph, and edge shade. Night is the default. Four manual skies and one saved-location automatic option are offered. |
| Moon and date | Original rotating moon, aperture, and date needle, using Wear OS lunar position and Samsung's original 31-angle date mapping. Samsung's calendar tap action remains unported. |
| Compass | Original no-data graphic. Live heading and compass tap action remain unported. |
| Solar tracking | The saved-location mode calculates local sunrise, sunset, and the sun marker through the companion schedule provider. |
| Always-on display | Original ambient artwork and hour/minute hand layers. The seconds and subdials are hidden. Samsung's separate low-power hand enlargement and offload behavior remain unported. |
| Customization and complications | WFF sky picker. The moon and compass positions are built-in elements. Samsung-specific complication providers, flows, and editing behavior remain unported. |


## Version 0.2

- Ambient composition simplified. The watch accepted the two-hand offload layout.
- Calendar and Samsung Compass tap-to-open restored using WFF Launch.
- All four manual sky choices confirmed by the user on the Watch8 Classic.
- Remaining: live on-face compass heading, automatic sky switching, solar marker tracking, Samsung's custom animations, and verification of sustained on-wrist AOD.

## Version 0.3

- The user confirmed that AOD works on-wrist. The second hand is intentionally hidden in AOD, matching the original Samsung code.
- Active art was resampled for its rendered size on the 438 × 438 panel. The main artwork remains the original Samsung artwork.
- Automatic selects sunrise artwork until local noon, noon artwork until sunset, sunset artwork for five minutes, then night. The original sun glyph follows Samsung's recovered vertical position rule.
- Remaining work includes live on-face compass heading, automatic location changes, Samsung's crossfades and proprietary interaction animations, and hardware verification of daylight transitions.

## Version 0.4

Implemented the one-second linear sky crossfade in Automatic, using WFF alpha animations and the original sky assets. Verified the signed update's installation, night rendering, and right-dial launch over ADB. The live compass dial, Samsung's picker/wake hand motion, and the pre-launch tap pulse remain open.

## Version 0.5.1

- Implemented a separate, user-started heading provider. ADB confirmed real sensor updates, delivery to the WFF complication, and the live rotating compass markings. The compass is session-based, with a 90-second limit and approximately two-second refreshes on the tested watch.
- The tap pulse is encoded using the recovered circle scale, opacity, timing, and easing. The calendar tap opened Calendar on hardware. Full pulse visibility before an app opens is unverified because the launcher can cover the face immediately.
- The original preview-to-live hand choreography remains unported. Samsung's legacy code drives it with preview lifecycle callbacks and two sets of time values that the WFF analog clock does not expose. Continuous second-hand sweep remains active.

## Version 0.5.2

Replaced immediate app launches with a 450 ms pulse in the transparent companion activity. Confirmed both destination launches occur after the pulse has had time to draw on the Watch8 Classic. Update both APKs together.

Version 0.5.4 matches Samsung's 10:08:30 preview pose. The picker-to-live animation remains unported. During the locked-state control test, the companion continued delivering heading samples while Samsung showed Keyguard.

## Version 0.5.7

Restored Samsung's larger ambient hand geometry and the edge shade. Replaced day-step lunar movement with offline quarter-event interpolation inside the bundled ephemeris range. Tested installation and analog AOD on the Watch8 Classic. Live location-based solar switching, Samsung's picker-to-live hand animation, and continuous compass rotation while locked remain open.

## Current feature comparison

The table counts 13 work areas. Seven are delivered, five have a remaining limitation or validation gap, and one remains unported.

| Area | Requested or original behavior | Astro Remastered status |
| --- | --- | --- |
| Artwork and resolution | Original assets at the watch's proportions | **Delivered.** Original artwork resampled for the 438 × 438 Watch8 Classic panel from the 480-unit scene. |
| Interactive analog clock | Hour, minute, and sweeping second hands with original shadow and layer order | **Delivered.** The three hands and shadows render on the watch. |
| Manual sky choices | Original sunrise, noon, sunset, and night artwork | **Delivered.** All four choices verified on the watch. |
| Lunar and calendar dial | Moon position and calendar needle | **Delivered.** Continuous quarter interpolation through 2030, with a Wear OS fallback outside that date range, and the original date scale. |
| Ambient appearance | Original background and enlarged hour and minute hands | **Delivered.** ADB captured analog AOD. The original also hides seconds in AOD. |
| Local build and delivery | Maintainable source, independent package/signature, and ADB installation | **Delivered.** Private source ZIP, signed face and companion APKs, validation, and comparison captures. |
| Calendar interaction | Open Calendar from the lunar dial | **Delivered.** ADB verified the shortcut. |
| Live compass | Moving dial with easy access | **Partial.** V0.6 adds on-face on/off, automatic pause while asleep or locked, and resume when awake and unlocked. The signed companion is still required. Locked dial motion remains unsupported. |
| Automatic solar scene and marker | Location-aware sunrise, sunset, and moving sun | **Partial.** Uses saved location through the companion schedule provider. Existing installs may need that provider selected once; a full outdoor transition test remains. |
| Original sky crossfade | One-second linear transition | **Partial.** Implemented for automatic sky changes. A full live transition remains unobserved. |
| Original tap feedback | Pulse visible alongside application launch | **Partial.** The Calendar pulse starts before app launch. The launcher can cover it early. The compass tap now toggles readings. |
| Ambient hardware offload | Original dedicated low-power rendering | **Partial.** The analog AOD appearance renders. Samsung has rejected hardware offload for some scene states. |
| Picker-to-live hand animation | Hands sweep from the preview pose to live time | **Open.** The original 10:08:30 pose is present. The Samsung picker callback needed for its choreography has no public WFF equivalent. |

Version 0.6.1 smooths the transitions into and out of AOD. The face crossfades over approximately half a second on the tested Watch8 Classic. The picker-to-live hand sweep is a separate animation and remains unported.

## Version 0.7.1 location-aware sky

Implemented approximate watch location, a three-day companion schedule, and a sixth sky choice for location-aware switching and the daylight-progress sun marker. The signed face and companion were installed on the Watch8 Classic. Daylight transitions and location refresh during travel still need observation.

## Face 0.7.2 and companion 0.4.0

Removed the compass dial's WFF launch target and the heading provider's tap action. Live headings remain available through the companion's toggle. Redesigned the compass and solar screens with round-screen controls and an animated entrance. On the Watch8 Classic, ADB verified bidirectional rotary event scrolling, circular touch scrolling, vertical swipe scrolling, and the solar screen opening.

## Face 0.7.3 and companion 0.4.1

Restored the compass dial toggle with a no-display tap handler. ADB on Watch8 Classic confirmed on and off, sensor start and stop, and the watch face remaining visible. Added the opt-in, bounded one-shot solar refresh for observed Location on events.

## Face 0.7.4 and companion 0.4.2

Reduced the minimum interval between moving heading updates from 200 ms to 100 ms and shortened the WFF interpolation from 220 ms to 140 ms. The renderer continues to request 60 fps interpolation with shortest-path heading handled in the provider. Actual delivery and rendering cadence depend on Wear OS. Stationary refresh and screen-off behavior are unchanged.

## Companion 0.4.3

Isolated the hidden dial toggle in its own task so it cannot bring the existing Astro Compass UI to the foreground. ADB tested on and off with the companion already open in the background. Both taps left the watch face visible.

The one-shot location test on Watch8 Classic recorded one 15-second location registration for one off-to-on transition. The first test timed out with zero locations returned and the previous fix was preserved.
The repeat test on companion 0.4.3 registered once, received one fix after about 3.4 seconds, removed the request, and republished the solar schedule. No repeat request was observed during the 19-second capture. The watch Location setting was left on.

## Companion 0.4.4

Added a startup catch-up for the optional one-shot solar location refresh. It uses the remembered Location-off state and a six-hour startup throttle when the switch history is unavailable.
ADB verified zero requests while force-stopped, one 15-second request on the next cold start, and zero on an immediate second cold start. The watch did not return a fresh fix in that attempt, so Astro retained the saved fix.

## Companion 0.4.5

Displays the current saved solar location and separate last successful manual and automatic fixes. Source records are stored locally and survive changes to the automatic refresh option.

## Companion 0.4.7

Shared the one-shot lookup across both refresh paths, prefer fused location, and reuse a recent fix when fresh location is unavailable. Added city and country resolution and a disabled travel permission confirmation.
ADB confirmed both paths recorded a reused fix with its original time, the device geocoder resolved locality and country, and Travel updates allowed was disabled. The automatic path republished the solar schedule.

## Companion 0.4.8

Uses a single bounded timed listener to wait for a newly measured fix, verifies its monotonic sample timestamp, and removes the listener once a fix arrives. Added optional precise permission for high-accuracy requests.

## Companion 0.4.9

Uses the fused provider when it exists, including during startup of the Location stack. If Wear OS throttles a background automatic refresh and no fresh fix arrives, the next companion opening can retry once automatically.
ADB verified a fresh manual sample 1.8 seconds after its request. Wear OS stretched the automatic background provider request to 10 minutes, so this bounded attempt reused the recent fix. Reopening the companion triggered an automatic catch-up with a new sample 2.0 seconds after its request. The solar schedule was republished after both fresh fixes.

## Companion 0.4.10

Replaced the active background solar request with a 45-second passive listener. Watch8 Classic ADB confirmed that Samsung Compass owned the active GPS request. Astro received one new passive sample 3.2 seconds after its request started, removed its listener, and republished the solar schedule with its companion screen closed.

## Companion 0.4.11

Routed the legacy CompassPulse component to the hidden dial toggle, removed the Samsung Compass launch branch from the Calendar pulse activity, and applied no-animation flags to the heading complication tap. ADB verified an on/off/on sequence with the watch face staying in focus. The first heading arrived 153 ms and 97 ms after the two enable taps. On-screen animation frame cadence was not measured.

## Face 0.7.5 and companion 0.4.12

The heading provider sends the previous angle and the sample clock phase with each heading. The face interpolates directly from those values over 140 ms, so interpolation no longer depends on the renderer starting a new transform animation on each complication update. Angle endpoints are adjacent across north. Sampling and the heading publication limit are unchanged.

The original ADB recording showed 8.2 distinguishable heading changes per second during one wrist turn and about 22 per second after wake. The updated build showed 14.4 distinguishable changes per second during the eight seconds after enable with about 25 captured frames per second. A separate SurfaceFlinger sample of the watch-face layer later in the same run showed about 24–26 presented frames per second under test conditions. These are capture and compositor measurements, not a measurement of physical panel refresh.

## Face 0.7.7 and companion 0.4.14

The heading sender now accepts moving updates at up to 25 per second and supplies a 100 ms interpolation segment starting at the prior segment’s position. It publishes to a shared in-memory sample. The per-reading preference writes were removed. Sampling remains restricted to an awake, unlocked watch with the compass enabled, and a stationary watch still gets a two-second refresh.
The new ADB recording showed 71 distinguishable compass positions over the four uninterrupted seconds just after enable (17.8 changes per second, with 24 video frames per second). A later unbroken eight-second turn measured 17.9. Heading delivery was generally 19–22 readings per second during movement. The 22 visible position changes per second target was not reached in the new immediate-enable test.

## Face 0.7.8 and companion 0.4.15

Filter small sensor fluctuations on an unwrapped heading and make adjacent compass animation segments share an endpoint. Use one fractional-second clock source for phase and a shorter 65 ms transition. The faster heading publishing and in-memory readings remain. The Watch8 Classic ADB capture showed the dial following the wrist in both directions and crossing north. The user reported no vibration in the verification turn.

## Face 0.7.11 and companion 0.4.16

Removed the fixed location sky option at the user's request. The remaining Automatic option uses the saved location. Its full-screen solar schedule has full-display bounds, is not an editor-editable user slot, supports `RANGED_VALUE EMPTY` for the system fallback, and defaults to Astro's provider. The provider supplies location-based editor preview data when a fix exists. The prior bottom-only bounds clipped the automatic sky to a small oval. Build 0.7.10 omitted the required `EMPTY` fallback and crashed; 0.7.11 restores it. On the Watch8 Classic, ADB confirmed the WFF renderer stays active, captured the expected morning sunrise sky and sun marker at a the last fix location sunrise time, then captured analog AOD after the display dozed eight seconds later.
