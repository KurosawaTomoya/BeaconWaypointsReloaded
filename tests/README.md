Validate-on-use regression harness

Run with Java 21 and the Gradle version declared in gradle/wrapper/gradle-wrapper.properties:

    gradle --no-daemon --console=plain -I tests/validate-on-use.gradle validateOnUseTest build

If the project's wrapper JAR is available, replace gradle with the normal wrapper command. This checkout did not contain gradle/wrapper/gradle-wrapper.jar during implementation; the verified run used the already installed Gradle 8.14.4 distribution, without modifying build.gradle or dependencies.

This is an opt-in Java main/assertion harness, not JUnit. The default Gradle test task still reports NO-SOURCE. It reuses the project's existing main compileClasspath to obtain Paper API and its existing transitive dependencies, and compiles fixtures with --release 21. It neither starts a server nor runs the plugin lifecycle, Metrics, saves, network calls, or a payment provider.

Coverage:
    Loaded valid beacon retention; AIR/CAVE_AIR/VOID_AIR/STONE/WATER removal across public, pinned, private (multiple owners), inactive maps.
    Missing world, unloaded chunk, out-of-height coordinate safety; negative chunk coordinates; no chunk loading from the manager validator.
    Private index registration/replacement/re-add/removal, legacy owner normalization, null guards and save snapshot exclusion after deletion.
    Selected-destination chunk preparation followed by readiness/BEACON validation; explicit injected not-ready case retains data.
    Actual teleport entry rejection before config/payment/scheduling; localized rejection key and GUI closure.
    Actual compiled warmup callback: valid non-launch/bypass path, removed beacon after selection, unavailable world after selection.

Limits:
    Bukkit/World/Player are deterministic Java dynamic proxies: a recorded teleport call is NOT evidence of a Minecraft player moving.
    The warmup callback fixture uses reflection against this source's compiled anonymous class. The fixtures also inject isolated Bukkit/plugin static fields. These are TEST-ONLY internals, not production APIs, and may need updating after Paper/compiler/source changes.
    No server scheduler ticks, region ownership, world generation/I/O, real GUI clicks, permission plugins, protection events, Essentials transactions, XP/items, or persistence/restart integration is tested.
    Launch/descent potion behavior requires Paper's runtime RegistryAccess provider, absent in this API-only harness. An exploratory launch invocation hit that limit; it is not counted as a passing test. Production launch/descent validation and transient-state cleanup were compiled and source-inspected, not server-tested.

On-use policy:
    The manager validator never loads worlds/chunks. Unavailable is not missing.
    Only a selected teleport destination may request getChunkAt, preserving the old getBeaconStatus implicit destination-loading flow. The manager then rechecks isChunkLoaded before reading a block or deleting anything. This synchronous existing-design behavior can incur chunk I/O; it is not a background cleanup job and adds no persistent chunk tickets.
    Warmup re-prepares the selected destination. During active launch/descent tasks, unavailable cancels safely without deleting data or forcing a cleanup load.
