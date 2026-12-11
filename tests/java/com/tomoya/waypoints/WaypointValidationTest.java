package com.tomoya.waypoints;

import com.tomoya.BeaconWaypointsReloaded;
import com.tomoya.LanguageManager;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.EntityType;
import org.bukkit.scheduler.BukkitRunnable;


import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/** Deterministic API-proxy regression tests; run with tests/validate-on-use.gradle. */
public final class WaypointValidationTest {
    private static final UUID OWNER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID OTHER = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final WaypointCoord COORD = new WaypointCoord(-17, 64, -1, "world");
    private static boolean worldPresent = true;
    private static boolean loaded = true;
    private static Material material = Material.BEACON;
    private static int blockReads;
    private static int destinationLoads;
    private static boolean allowDestinationLoads;
    private static boolean destinationReady;
    private static int messages;
    private static int closed;
    private static int teleports;

    private static Player currentPlayer;
    private static World currentWorld;
    private static String lastMessage;
    private static int cases;

    public static void main(String[] args) throws Exception {
        Block block = proxy(Block.class, (method, values) -> {
            if (method.equals("getType")) return material;
            throw new AssertionError("Unexpected block operation: " + method);
        });
        Chunk chunk = proxy(Chunk.class, (method, values) -> {
            throw new AssertionError("Unexpected chunk operation: " + method);
        });
        World world = proxy(World.class, (method, values) -> switch (method) {
            case "getMinHeight" -> -64;
            case "getMaxHeight" -> 320;
            case "getName" -> "world";
            case "isChunkLoaded" -> {
                require((int) values[0] == -2 && (int) values[1] == -1, "negative chunk coordinates");
                yield loaded;
            }
            case "getBlockAt" -> {
                require(loaded, "must not read unloaded chunk");
                blockReads++;
                yield block;
            }
            case "getChunkAt" -> {
                require(allowDestinationLoads, "validator must not load chunks");
                require((int) values[0] == -2 && (int) values[1] == -1, "selected destination chunk");
                destinationLoads++;
                loaded = destinationReady;
                yield chunk;
            }
            case "getNearbyEntities" -> List.of(currentPlayer);
            default -> throw new AssertionError("Unexpected world operation (including loading): " + method);
        });
        Server server = proxy(Server.class, (method, values) -> switch (method) {
            case "getWorld" -> worldPresent ? world : null;
            case "getPlayer" -> null; // owners offline; no profile lookups
            case "getLogger" -> Logger.getLogger("WaypointValidationTest");
            case "getName", "getVersion", "getBukkitVersion" -> "deterministic-test";
            default -> throw new AssertionError("Unexpected server operation: " + method);
        });
        // Test process only: Bukkit.setServer logs via a real ServerBuildInfo provider,
        // which is deliberately absent in this no-server API harness.
        Field serverField = Bukkit.class.getDeclaredField("server");
        serverField.setAccessible(true);
        serverField.set(null, server);
        Player player = proxy(Player.class, (method, values) -> switch (method) {
            case "sendMessage" -> { messages++; lastMessage = (String) values[0]; yield null; }
            case "closeInventory" -> { closed++; yield null; }
            case "getType" -> EntityType.PLAYER;
            case "getUniqueId" -> OWNER;
            case "getName" -> "owner";
            case "getLocation" -> new Location(currentWorld, -16.5, 65, -0.5);
            case "hasPermission" -> true; // exercise existing bypass path, not a payment provider
            case "teleport" -> { teleports++; yield true; }

            default -> throw new AssertionError("Unexpected player operation (including payment/teleport): " + method);
        });
        currentPlayer = player;
        currentWorld = world;
        LanguageManager language = new LanguageManager();
        Field strings = LanguageManager.class.getDeclaredField("messages");
        strings.setAccessible(true);
        HashMap<String, String> translations = new HashMap<>();
        translations.put("beacon-unavailable", "unavailable");
        translations.put("waypoint-does-not-exist", "missing");
        strings.set(language, translations);
        setStatic("languageManager", language);

        WaypointManager manager = populated();
        require(manager.validateBeaconOnUse(COORD) == WaypointManager.BeaconAvailability.VALID, "valid beacon");
        require(manager.getNumPrivateWaypoints() == 2 && manager.hasWaypointAtCoord(COORD), "valid retained");
        pass("loaded BEACON retains all records");

        for (Material replacement : new Material[]{Material.AIR, Material.CAVE_AIR, Material.VOID_AIR, Material.STONE, Material.WATER}) {
            manager = populated();
            material = replacement;
            require(manager.validateBeaconOnUse(COORD) == WaypointManager.BeaconAvailability.MISSING, "missing " + replacement);
            require(!manager.hasWaypointAtCoord(COORD), "all coordinate maps empty");
            require(manager.getPrivateWaypoint(OWNER, COORD) == null && manager.getPrivateWaypoint(OTHER, COORD) == null, "both owners removed");
            require(manager.getNumPrivateWaypoints() == 0, "private maps empty");
            require(manager.getPlayer(OWNER).toJSON().get("waypoints").toString().equals("[]"), "save snapshot excludes removed entries");
            pass(replacement + " removes public + pinned + both private + inactive");
        }

        manager = populated();
        loaded = false;
        blockReads = 0;
        require(manager.validateBeaconOnUse(COORD) == WaypointManager.BeaconAvailability.UNAVAILABLE, "unloaded unavailable");
        require(blockReads == 0 && manager.getNumPrivateWaypoints() == 2, "unloaded retained without block read");
        require(new Waypoint(OWNER, COORD).getBeaconStatus() == 0 && blockReads == 0, "status unloaded safe");
        pass("unloaded chunk retained without block reads/loading");

        worldPresent = false;
        require(manager.validateBeaconOnUse(COORD) == WaypointManager.BeaconAvailability.UNAVAILABLE, "missing world unavailable");
        require(new Waypoint(OWNER, COORD).getBeaconStatus() == 0 && manager.getNumPrivateWaypoints() == 2, "missing world safe");
        pass("missing world retained and status null-safe");
        worldPresent = true;
        loaded = true;
        for (int y : new int[]{-65, 320}) {
            blockReads = 0;
            require(manager.validateBeaconOnUse(new WaypointCoord(-17, y, -1, "world")) == WaypointManager.BeaconAvailability.UNAVAILABLE, "height bounds");
            require(blockReads == 0, "no out-of-height block reads");
        }
        pass("out-of-height coordinates unavailable without deletion");

        manager = new WaypointManager();
        Waypoint first = new Waypoint(OTHER, COORD);
        manager.addPrivateWaypoint(OWNER, null, first);
        require(first.getOwnerUUID().equals(OWNER), "player map owns record, including legacy mismatch");
        require(manager.getPlayer(OWNER) == manager.addPlayer(OWNER, "again"), "addPlayer does not replace indexed data");
        manager.addPrivateWaypoint(OWNER, "owner", first);
        Waypoint replacement = new Waypoint(OTHER, COORD);
        manager.addPrivateWaypoint(OWNER, "owner", replacement);
        require(manager.getPrivateWaypointsAtCoord(COORD).size() == 1, "replace/re-add deduplicates index");
        require(manager.getPrivateWaypoint(OWNER, COORD) == replacement, "replacement stored");
        require(manager.removePrivateWaypoint(OWNER, COORD) == replacement && !manager.hasWaypointAtCoord(COORD), "remove clears bucket");
        require(manager.removePrivateWaypoint(OTHER, COORD) == null, "unknown owner null guard");
        try {
            manager.addPrivateWaypoint(null, null, first);
            throw new AssertionError("expected null UUID rejection");
        } catch (NullPointerException expected) { /* fail before mutation */ }
        require(manager.getNumPrivateWaypoints() == 0, "null UUID did not mutate data");
        pass("private index create/replace/re-add/remove, legacy ownership, null guards");

        manager = populated();
        setStatic("waypointManager", manager);
        material = Material.STONE;
        messages = closed = 0;
        Waypoint start = new Waypoint(OWNER, COORD);
        // plugin static field deliberately remains null: rejection must precede config/payment/scheduling.
        WaypointHelper.teleport(start, start, player, false);
        require(messages == 1 && closed == 1 && lastMessage.endsWith("missing"), "invalid use feedback and GUI close");
        require(!manager.hasWaypointAtCoord(COORD), "teleport entry removed data before any payment");
        pass("actual teleport entry rejects missing before config/payment/scheduling");

        manager = populated();
        setStatic("waypointManager", manager);
        loaded = false;
        allowDestinationLoads = true;
        destinationReady = false; // injected not-ready result: must not imply absence
        destinationLoads = 0;
        blockReads = messages = closed = 0;
        WaypointHelper.teleport(start, start, player, false);
        require(messages == 1 && closed == 1 && lastMessage.endsWith("unavailable"), "unavailable feedback");
        require(blockReads == 0 && manager.getNumPrivateWaypoints() == 2, "unavailable entry retains data");
        require(destinationLoads == 1, "only selected destination requested for legitimate teleport");
        pass("actual teleport entry rejects not-ready destination without charging/deleting/block reads");

        destinationReady = true;
        destinationLoads = 0;
        material = Material.BEACON;
        messages = closed = 0;
        require(WaypointHelper.prepareDestinationOnUse(start, player), "selected remote beacon prepared");
        require(destinationLoads == 1 && manager.getNumPrivateWaypoints() == 2 && messages == 0, "ready remote beacon retained");
        pass("legitimate selected-destination load completes before validation and preserves valid beacon");

        manager = populated();
        setStatic("waypointManager", manager);
        loaded = false;
        material = Material.STONE;
        require(!WaypointHelper.prepareDestinationOnUse(start, player), "loaded destination missing");
        require(!manager.hasWaypointAtCoord(COORD), "absence confirmed only after selected chunk ready");
        pass("selected-destination load then verified non-BEACON removes all coordinate records");

        manager = populated();
        setStatic("waypointManager", manager);
        loaded = true;
        material = Material.BEACON;
        messages = closed = 0;
        require(WaypointHelper.validateWaypointOnUse(start, player), "valid helper returns true");
        require(messages == 0 && closed == 0, "valid use has no GUI/message side effects");
        pass("valid helper allows existing flow without feedback/GUI side effects");

        // Exercise actual compiled delayed callbacks, without scheduling a server or
        // constructing a JavaPlugin. Captured fields are pinned to this source; these
        // reflection fixtures are test-only and fail if the layout changes.
        BukkitRunnable warmup = warmupTask(start, player, world);
        teleports = 0;
        warmup.run();
        require(teleports == 1 && manager.hasWaypointAtCoord(COORD), "valid warmup uses bypass and teleports");
        pass("actual warmup callback preserves valid non-launch teleport and bypass flow");

        material = Material.STONE;
        teleports = messages = closed = 0;
        warmup.run();
        require(teleports == 0 && messages == 1 && closed == 1 && !manager.hasWaypointAtCoord(COORD), "warmup missing rechecked before payment/teleport");
        pass("actual warmup callback rejects beacon removed after selection before payment/teleport");

        manager = populated();
        setStatic("waypointManager", manager);
        worldPresent = false;
        teleports = blockReads = 0;
        warmup.run();
        require(teleports == 0 && blockReads == 0 && manager.getNumPrivateWaypoints() == 2, "warmup world unavailable retained");
        pass("actual warmup callback rejects missing world without deletion/block reads");
        worldPresent = true;
        loaded = true;
        // Launch/descent effects require Paper's runtime RegistryAccess provider.
        // Do not invent a fake provider to claim those integration paths passed.
        System.out.println("PASS: " + cases + " deterministic cases; no live server integration.");
    }

    private static BukkitRunnable warmupTask(Waypoint waypoint, Player player, World world) throws Exception {
        Constructor<?> constructor = Class.forName("com.tomoya.waypoints.WaypointHelper$1").getDeclaredConstructors()[0];
        constructor.setAccessible(true);
        return (BukkitRunnable) constructor.newInstance(waypoint, player, waypoint, true,
                new Location(world, -16.5, 65, -0.5), false, false,
                new Location(world, -16.5, 65, -0.5), null, 1, 1, COORD, null);
    }


    private static WaypointManager populated() {
        WaypointManager manager = new WaypointManager();
        manager.addPublicWaypoint(new Waypoint(OWNER, COORD));
        manager.addPinnedWaypoint(new Waypoint(OTHER, COORD)); // tolerate legacy overlapping public maps
        manager.addInactiveWaypoint(new Waypoint(OWNER, COORD));
        manager.addPrivateWaypoint(OWNER, "owner", new Waypoint(OWNER, COORD));
        manager.addPrivateWaypoint(OTHER, null, new Waypoint(OTHER, COORD));
        return manager;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void pass(String description) {
        cases++;
        System.out.println("PASS " + cases + ": " + description);
    }

    private static void setStatic(String name, Object value) throws Exception {
        Field field = BeaconWaypointsReloaded.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(null, value);
    }

    private interface Call { Object invoke(String method, Object[] values); }

    private static <T> T proxy(Class<T> type, Call handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (object, method, values) -> {
            if (method.getName().equals("equals")) return object == values[0];
            if (method.getName().equals("hashCode")) return System.identityHashCode(object);
            if (method.getName().equals("toString")) return "Test" + type.getSimpleName();
            return handler.invoke(method.getName(), values);
        }));
    }
}
