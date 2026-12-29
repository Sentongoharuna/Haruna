# DU Camera 107.3 · V300.06

ARM64 test build for installation over 107.2.

* Tap Pages, then scroll and choose a row. Tap the current reading, title or page counter to return to the directory. Back retraces the route even after entering from the directory with an arrow. Home returns to this copy’s dashboard.
* Short widgets place the scroll area above the arrows. On the smallest sizes, enlarge the widget for the full set of controls.
* On Android 12 and later the main page button stays in the widget. Where a separate tool is available, its name appears under the reading. Tap ↗ to open it explicitly. Android permission and VPN consent, camera capture, editors, authentication and source links can need a separate screen.
* Mode Monitor offers a local mode list, settings and last-take information. World Monitor’s map button selects the map. Unavailable dashboard destinations lead to the available pages. Private data and live services still require permissions and setup.
* Calls & Messages and Field Monitor now send just one layout on fixed-size launchers. The phone keypad explains what to do when Call is pressed with no number entered.
* Recording and thermal handling are unchanged. Background and visual tasks can pause during capture.

The Android 15 widget test binds all providers and visits each row present on the emulator. It verifies the primary button and separate activity targets, exercises local navigation and reversible settings and records counts in buttons.csv. The emulator has no personal accounts, contacts or SIM. A binding check does not verify an external service or complete an outgoing call, transfer or VPN connection.
