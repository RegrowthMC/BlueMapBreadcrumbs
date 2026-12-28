# BlueMapBreadcrumbs

BlueMapBreadcrumbs displays recent player trails on BlueMap. The server controls
collection and retention through `tracking.frequency` and `tracking.duration`
(seconds) in `config.yml`; the existing hide settings still apply.

The **Breadcrumbs** slider in the map lets each viewer show a shorter history.
Its maximum, **All (N sec)**, shows the current server limit. Arrow keys adjust the
window by one second; Home and End select the minimum and full window. The control is unavailable until a trail
supplies that limit, and it never increases server retention. BlueMap's existing
marker-set switch still shows or hides the trails. Preferences are saved only
when BlueMap allows cookies/local storage; otherwise they last for that page.

On viewers exposing `registerSettingsSection`, the control joins the Settings
menu and Reset All Settings also clears its saved preference. Stock BlueMap 5.31
uses the popover instead; move the slider to **All (N sec)** there to reset the window.
The addon does not replace BlueMap's reset function.

The addon installs its script and stylesheet through BlueMap's web API. It does
not change BlueMap core or create another player-history endpoint. Older viewers
without the addon continue to display ordinary server-retained line markers.

History filtering is a display preference, not access control: viewers receive
the server-retained trail. Ages advance from receipt of a published snapshot;
network delay or an initially cached response can delay visual expiry. Repeated
or older frames do not reset the age of an already received trail. Server
sampling, hiding and cache expiry keep their existing timing.

Build with Java 25 using `./gradlew build shadowJar`. Run the dependency-free
viewer checks with `node --test test/viewer.test.cjs` (Node 20 or newer).
