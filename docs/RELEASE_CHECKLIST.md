# Parents Bus Tracker Release Checklist

## Scope Guard

- Tracks exactly one configured bus ID.
- Reads bus data from the configured backend only.
- Does not request parent location permission.
- Does not upload or infer parent location.
- Does not run live tracking in the background.
- Does not use foreground service, WorkManager, AlarmManager, Firebase, Google Maps, Mapbox, SMS, or geofencing.
- Does not fetch all buses or route history.

## Backend Load Guard

- Live tracking uses SSE first, WebSocket second, and controlled polling as fallback.
- Polling is foreground-only and clamped between 10 and 60 seconds.
- Route config is loaded separately from live location and refreshed manually or when selected bus/settings change.
- Latest location requests call only `GET /bus/{busId}/location/latest`.
- Route config requests call only `GET /bus/{busId}/config`.

## QA Flow

1. Launch the app.
2. Confirm Splash opens Settings when API base URL or Bus ID is missing.
3. Enter API base URL, selected Bus ID, and optional selected Stop ID.
4. Enable alerts and optional notifications only if desired.
5. Save settings and confirm Home opens.
6. Confirm route details and stops load for the selected bus only.
7. Start live tracking while Home is visible.
8. Confirm the selected bus marker updates.
9. Confirm pickup stop distance and Approx ETA update when a selected stop has coordinates.
10. Confirm stale, offline, disconnected, route-config, near-stop, and arrived alerts appear only when appropriate.
11. Stop tracking and confirm live connection closes.
12. Leave Home and confirm tracking stops.

## Release Build Checks

- Run `:app:testDebugUnitTest`.
- Run `:app:assembleDebug`.
- For release signing, configure Android signing credentials outside source control.
- Keep `local.properties`, build outputs, APKs, and signing files out of git.
