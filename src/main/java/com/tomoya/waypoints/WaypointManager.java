package com.tomoya.waypoints;

import com.tomoya.LanguageManager;
import com.tomoya.BeaconWaypointsReloaded;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.*;

public class WaypointManager {
    private HashMap<WaypointCoord, Waypoint> publicWaypoints;
    private HashMap<WaypointCoord, Waypoint> pinnedWaypoints;
    private HashMap<UUID, WaypointPlayer> waypointPlayers;
    private HashMap<WaypointCoord, Waypoint> inactiveWaypoints;
    private HashMap<WaypointCoord, List<Waypoint>> privateWaypointsByCoord;

    public WaypointManager() {
        publicWaypoints = new HashMap<>();
        pinnedWaypoints = new HashMap<>();
        waypointPlayers = new HashMap<>();
        inactiveWaypoints = new HashMap<>();
        privateWaypointsByCoord = new HashMap<>();
    }

    /**
     * Adds a waypoint to the public waypoint list
     * @param waypoint
     */
    public void addPublicWaypoint(Waypoint waypoint) {
        this.publicWaypoints.put(waypoint.getCoord(), waypoint);
    }

    /**
     * Removes a waypoint from the public waypoint list
     * @param coord
     */
    public Waypoint removePublicWaypoint(WaypointCoord coord) {
        Waypoint waypoint = pinnedWaypoints.remove(coord);
        if (waypoint == null)
            return publicWaypoints.remove(coord);
        return waypoint;
    }

    /**
     * Adds a waypoint to the pinned group
     * @param waypoint
     */
    public void pinWaypoint(Waypoint waypoint) {
        WaypointCoord coord = waypoint.getCoord();
        this.pinnedWaypoints.put(coord, this.publicWaypoints.get(coord));
        this.publicWaypoints.remove(coord);
        this.pinnedWaypoints.get(coord).setPinned(true);
    }

    /**
     * Removes a waypoint from the pinned group
     * @param waypoint
     */
    public void unpinWaypoint(Waypoint waypoint) {
        WaypointCoord coord = waypoint.getCoord();
        this.publicWaypoints.put(coord, this.pinnedWaypoints.get(coord));
        this.pinnedWaypoints.remove(coord);
        this.publicWaypoints.get(coord).setPinned(false);
    }

    /**
     * Adds a private waypoint for a player
     * @param uuid
     * @param username
     * @param waypoint
     */
    public void addPrivateWaypoint(UUID uuid, String username, Waypoint waypoint) {
        Objects.requireNonNull(uuid, "uuid");
        Objects.requireNonNull(waypoint, "waypoint");
        Objects.requireNonNull(waypoint.getCoord(), "waypoint.coord");
        WaypointPlayer owner = waypointPlayers.computeIfAbsent(uuid, key -> new WaypointPlayer(key, username));
        // The player map is authoritative for ownership, including loaded legacy data.
        removePrivateWaypoint(uuid, waypoint.getCoord());
        waypoint.setOwnerUUID(uuid);
        owner.addWaypoint(waypoint);
        privateWaypointsByCoord.computeIfAbsent(waypoint.getCoord(), k -> new ArrayList<>()).add(waypoint);
    }

    /**
     * Removes a waypoint from a player's private waypoint list
     * @param uuid
     * @param coord
     */
    public Waypoint removePrivateWaypoint(UUID uuid, WaypointCoord coord) {
        if (waypointPlayers.containsKey(uuid)) {
            Waypoint removed = waypointPlayers.get(uuid).removeWaypoint(coord);

            // THÊM MỚI: Xóa waypoint khỏi bộ đệm tọa độ
            if (removed != null) {
                List<Waypoint> listAtCoord = privateWaypointsByCoord.get(coord);
                if (listAtCoord != null) {
                    listAtCoord.remove(removed);
                    if (listAtCoord.isEmpty()) {
                        privateWaypointsByCoord.remove(coord); // Dọn dẹp rác nếu ko còn waypoint nào ở tọa độ này
                    }
                }
            }
            return removed;
        }
        return null;
    }

    /**
     * Returns a waypoint from the public waypoint list
     * @param coord
     */
    public Waypoint getPublicWaypoint(WaypointCoord coord) {
        Waypoint waypoint = pinnedWaypoints.get(coord);
        if (waypoint == null)
            return publicWaypoints.get(coord);
        return waypoint;
    }

    /**
     * Returns a waypoint from the public waypoint list
     * @param location
     */
    public Waypoint getPublicWaypoint(Location location) {
        return publicWaypoints.get(new WaypointCoord(location));
    }

    /**
     * Returns a HashMap of all public waypoints
     * @return waypoints
     */
    public HashMap<WaypointCoord, Waypoint> getPublicWaypoints() {
        return publicWaypoints;
    }

    /**
     * Returns a collection of all public waypoints sorted alphabetically
     * @return waypoints
     */
    public Collection<Waypoint> getPublicWaypointsSortedAlphabetically() {
        return sortWaypointsAlphabetically(this.publicWaypoints.values());
    }

    /**
     * Add a waypoint to the pinned list
     * @param waypoint
     */
    public void addPinnedWaypoint(Waypoint waypoint) {
        pinnedWaypoints.put(waypoint.getCoord(), waypoint);
    }

    /**
     * Returns a waypoint from the pinned waypoint list
     * @param coord
     * @return
     */
    public Waypoint getPinnedWaypoint(WaypointCoord coord) {
        return pinnedWaypoints.get(coord);
    }

    /**
     * Returns a HashMap of all pinned waypoints
     * @return pinnedWaypoints
     */
    public HashMap<WaypointCoord, Waypoint> getPinnedWaypoints() {
        return pinnedWaypoints;
    }

    /**
     * Returns a collection of all pinned waypoints sorted alphabetically
     * @return
     */
    public Collection<Waypoint> getPinnedWaypointsSortedAlphabetically() {
        return sortWaypointsAlphabetically(this.pinnedWaypoints.values());
    }

    /**
     * Returns a waypoint from a player's private waypoint list
     * @param uuid
     * @param coord
     */
    public Waypoint getPrivateWaypoint(UUID uuid, WaypointCoord coord) {
        if (waypointPlayers.containsKey(uuid))
            return waypointPlayers.get(uuid).getWaypoint(coord);
        return null;
    }

    /**
     * Returns a waypoint from a player's private waypoint list
     * @param uuid
     * @param location
     */
    public Waypoint getPrivateWaypoint(UUID uuid, Location location) {
        if (waypointPlayers.containsKey(uuid))
            return waypointPlayers.get(uuid).getWaypoint(new WaypointCoord(location));
        return null;
    }

    /**
     * Returns a HashMap of all private waypoints for a player
     * @return waypoints
     */
    public HashMap<WaypointCoord, Waypoint> getPrivateWaypoints(UUID uuid) {
        if (waypointPlayers.containsKey(uuid))
            return waypointPlayers.get(uuid).getWaypoints();
        else return null;
    }

    /**
     * Returns all private waypoints at a location
     * @param waypointCoord
     * @return privateWaypoints
     */
    public List<Waypoint> getPrivateWaypointsAtCoord(WaypointCoord waypointCoord) {
        List<Waypoint> waypoints = privateWaypointsByCoord.get(waypointCoord);
        return waypoints != null ? new ArrayList<>(waypoints) : new ArrayList<>();
    }

    /**
     * Returns the total number of private waypoints between all players
     * @return numPrivateWaypoints
     */
    public int getNumPrivateWaypoints() {
        int numPrivateWaypoints = 0;
        for (WaypointPlayer waypointPlayer : waypointPlayers.values())
            numPrivateWaypoints += waypointPlayer.getWaypoints().size();
        return numPrivateWaypoints;
    }

    /**
     * Returns a collection of all private waypoints for a player sorted alphabetically
     * @param uuid
     * @return waypoints
     */
    public Collection<Waypoint> getPrivateWaypointsSortedAlphabetically(UUID uuid) {
        ArrayList<Waypoint> waypoints = new ArrayList<>(waypointPlayers.get(uuid).getWaypoints().values());
        for (WaypointPlayer player : getWaypointPlayers().values()) {
            if (!player.getUUID().equals(uuid)) {
                for (Waypoint privateWaypoint : player.getWaypoints().values()) {
                    if (privateWaypoint.sharedWithPlayer(uuid)) {
                        waypoints.add(privateWaypoint);
                    }
                }
            }
        }
        return sortWaypointsAlphabetically(waypoints);
    }

    /**
     * Returns a collection of private waypoints owned by the player that are not already shared with the other player
     * @param ownerUUID
     * @param shareUUID
     * @return waypoints
     */
    public Collection<Waypoint> getPrivateOwnedWaypointsSortedAlphabetically(UUID ownerUUID, UUID shareUUID) {
        ArrayList<Waypoint> waypoints = new ArrayList<>();
        for (Waypoint waypoint : waypointPlayers.get(ownerUUID).getWaypoints().values()) {
            if (!waypoint.sharedWithPlayer(shareUUID)) {
                waypoints.add(waypoint);
            }
        }
        return sortWaypointsAlphabetically(waypoints);
    }

    /**
     * Returns a HashMap of all waypoints where the beacon has been placed, but a waypoint has not been created
     * @return
     */
    public HashMap<WaypointCoord, Waypoint> getInactiveWaypoints() {
        return this.inactiveWaypoints;
    }

    /**
     * @param waypoint
     */
    public void addInactiveWaypoint(Waypoint waypoint) {
        this.inactiveWaypoints.put(waypoint.getCoord(), waypoint);
    }

    /**
     * @param coord waypoint
     */
    public void removeInactiveWaypoint(WaypointCoord coord) {
        this.inactiveWaypoints.remove(coord);
    }

    /**
     * @param coord
     * @return waypoint
     */
    public Waypoint getInactiveWaypoint(WaypointCoord coord) {
        return this.inactiveWaypoints.get(coord);
    }

    /**
     * Sorts a collection of waypoints alphabetically
     * @param waypoints
     * @return
     */
    public Collection<Waypoint> sortWaypointsAlphabetically(Collection<Waypoint> waypoints) {
        List<Waypoint> sortedWaypoints = new ArrayList<>(waypoints);
        sortedWaypoints.sort(Comparator.comparing(Waypoint::getName));
        return sortedWaypoints;
    }

    /**
     * Returns a collection of all public and private waypoints at a location
     * @param coord
     * @return waypoints
     */
    public Collection<Waypoint> getAllWaypointsAtCoord(WaypointCoord coord) {
        List<Waypoint> waypoints = new ArrayList<>();

        Waypoint publicWp = getPublicWaypoint(coord);
        if (publicWp != null) {
            waypoints.add(publicWp);
        }

        List<Waypoint> privateWps = privateWaypointsByCoord.get(coord);
        if (privateWps != null) {
            waypoints.addAll(privateWps);
        }
        return waypoints;
    }

    /**
     * Cheap existence check using HashMap.containsKey (no list allocation) to see
     * if any waypoint (public, pinned, private or inactive) exists at the given
     * coordinate, without accessing world state or loading chunks.
     * @param coord
     * @return true if at least one waypoint exists at coord
     */
    public boolean hasWaypointAtCoord(WaypointCoord coord) {
        return publicWaypoints.containsKey(coord)
                || pinnedWaypoints.containsKey(coord)
                || inactiveWaypoints.containsKey(coord)
                || privateWaypointsByCoord.containsKey(coord);
    }

    /**
     * Adds a player to the waypoint player list
     * @param uuid
     * @return waypointPlayer
     */
    public WaypointPlayer addPlayer(UUID uuid, String username) {
        return waypointPlayers.computeIfAbsent(uuid, key -> new WaypointPlayer(key, username));
    }

    /**
     * Returns a WaypointPlayer from the waypoint player list
     * @param uuid
     * @return waypointPlayer
     */
    public WaypointPlayer getPlayer(UUID uuid) {
        return uuid != null ? waypointPlayers.get(uuid) : null;
    }

    /**
     * @return the waypointPlayers
     */
    public HashMap<UUID, WaypointPlayer> getWaypointPlayers() {
        return waypointPlayers;
    }

    /**
     * Get a player's username by their UUID
     * @param uuid
     * @return username
     */
    public String getPlayerUsername(UUID uuid) {
        return this.waypointPlayers.get(uuid).getUsername();
    }

    /**
     * Sends a message to online players that own a waypoint at the coordinate that it has been removed, and delete the waypoints
     * @param waypointCoord
     */
    public void removeWaypointsAtCoord(WaypointCoord waypointCoord) {
        //remove public waypoint
        Waypoint publicWaypoint = publicWaypoints.remove(waypointCoord);
        if (publicWaypoint != null) {
            Player messagePlayer = publicWaypoint.getOwnerUUID() == null ? null : Bukkit.getPlayer(publicWaypoint.getOwnerUUID());
            if (messagePlayer != null) {
                waypointRemoveNotify(publicWaypoint, messagePlayer, true);
            }
        }
        Waypoint pinnedWaypoint = pinnedWaypoints.remove(waypointCoord);
        if (pinnedWaypoint != null && pinnedWaypoint != publicWaypoint) {
            Player messagePlayer = pinnedWaypoint.getOwnerUUID() == null ? null : Bukkit.getPlayer(pinnedWaypoint.getOwnerUUID());
            if (messagePlayer != null)
                waypointRemoveNotify(pinnedWaypoint, messagePlayer, true);
        }

        //remove private waypoints
        for (Waypoint privateWaypoint : getPrivateWaypointsAtCoord(waypointCoord)) {
            removePrivateWaypoint(privateWaypoint.getOwnerUUID(), waypointCoord);

            //notify players who had private waypoints that it was removed
            Player messagePlayer = Bukkit.getPlayer(privateWaypoint.getOwnerUUID());
            if (messagePlayer != null) {
                waypointRemoveNotify(privateWaypoint, messagePlayer, false);
            }
        }

        //remove inactive waypoint
        Waypoint inactiveWaypoint = getInactiveWaypoint(waypointCoord);
        if (inactiveWaypoint != null)
            removeInactiveWaypoint(waypointCoord);
    }

    /**
     * Notifies a player that a waypoint they own has been removed
     * @param waypoint
     * @param player
     * @param publicMenu
     */
    public void waypointRemoveNotify(Waypoint waypoint, Player player, boolean publicMenu) {
        LanguageManager languageManager = BeaconWaypointsReloaded.getLanguageManager();
        player.sendMessage(ChatColor.RED + (publicMenu ? languageManager.getString("removed-public-waypoint") : languageManager.getString("removed-private-waypoint")) + " " + ChatColor.BOLD + waypoint.getName());
    }

    public enum BeaconAvailability {
        VALID, MISSING, UNAVAILABLE
    }

    /**
     * Validate only on use, on the server thread. An unloaded world/chunk is not
     * evidence of removal. Never load a chunk merely to clean up waypoint data.
     */
    public BeaconAvailability validateBeaconOnUse(WaypointCoord coord) {
        World world = Bukkit.getWorld(coord.getWorldName());
        if (world == null || coord.getY() < world.getMinHeight() || coord.getY() >= world.getMaxHeight()
                || !world.isChunkLoaded(coord.getX() >> 4, coord.getZ() >> 4))
            return BeaconAvailability.UNAVAILABLE;
        if (world.getBlockAt(coord.getX(), coord.getY(), coord.getZ()).getType() == Material.BEACON)
            return BeaconAvailability.VALID;
        removeWaypointsAtCoord(coord);
        return BeaconAvailability.MISSING;
    }
}