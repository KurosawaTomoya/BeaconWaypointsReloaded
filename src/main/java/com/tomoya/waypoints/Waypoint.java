package com.tomoya.waypoints;

import com.tomoya.LanguageManager;
import com.tomoya.BeaconWaypointsReloaded;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import java.util.ArrayList;
import java.util.Objects;
import java.util.UUID;

public class Waypoint implements Cloneable {
    private String name;
    private WaypointCoord coord;
    private Material icon;
    private UUID ownerUUID;
    private boolean isWaypoint;
    private boolean pinned;
    private ArrayList<UUID> playersDiscovered;
    private ArrayList<UUID> sharedPlayers;

    /**
     * @param ownerUUID
     */
    public Waypoint(UUID ownerUUID, WaypointCoord coord) {
        this.name = null;
        this.coord = coord;
        this.icon = Material.BEACON;
        this.ownerUUID = ownerUUID;
        this.isWaypoint = false;
        this.pinned = false;
        this.playersDiscovered = new ArrayList<>();
        this.sharedPlayers = new ArrayList<>();
    }

    /**
     * @param jsonWaypoint
     */
    public Waypoint(JSONObject jsonWaypoint) {
        LanguageManager languageManager = BeaconWaypointsReloaded.getLanguageManager();
        boolean dataError = false;

        Object jsonName = jsonWaypoint.get("name");
        if (jsonName == null) {
            dataError = true;
            BeaconWaypointsReloaded.getPlugin().getLogger().warning(languageManager.getString("missing-attribute") + " \"name\"");
        }
        else this.name = jsonName.toString();

        int x = 0, y = 0, z = 0;

        Object jsonX = jsonWaypoint.get("x");
        if (jsonX == null) {
            dataError = true;
            BeaconWaypointsReloaded.getPlugin().getLogger().warning(languageManager.getString("missing-attribute") + " \"x'\"");
        }
        else x = Integer.parseInt(jsonX.toString());

        Object jsonY = jsonWaypoint.get("y");
        if (jsonY == null) {
            dataError = true;
            BeaconWaypointsReloaded.getPlugin().getLogger().warning(languageManager.getString("missing-attribute") + " \"y\"");
        }
        else y = Integer.parseInt(jsonY.toString());

        Object jsonZ = jsonWaypoint.get("z");
        if (jsonZ == null) {
            dataError = true;
            BeaconWaypointsReloaded.getPlugin().getLogger().warning(languageManager.getString("missing-attribute") + " \"z\"");
        }
        else z = Integer.parseInt(jsonZ.toString());

        Object jsonWorldName = jsonWaypoint.get("world");
        if (jsonWorldName == null) {
            dataError = true;
            BeaconWaypointsReloaded.getPlugin().getLogger().warning(languageManager.getString("missing-attribute") + " \"world\"");
        }
        else {
            this.coord = new WaypointCoord(x, y, z, jsonWorldName.toString());
        }

        Object jsonIcon = jsonWaypoint.get("icon");
        if (jsonIcon == null) {
            dataError = true;
            BeaconWaypointsReloaded.getPlugin().getLogger().warning(languageManager.getString("missing-attribute") + " \"icon\"");
        }
        else this.icon = Material.valueOf(jsonIcon.toString());

        Object jsonOwnerUUID = jsonWaypoint.get("ownerUUID");
        if (jsonOwnerUUID == null) {
            dataError = true;
            BeaconWaypointsReloaded.getPlugin().getLogger().warning(languageManager.getString("missing-attribute") + " \"ownerUUID\"");
        }
        else this.ownerUUID = UUID.fromString(jsonOwnerUUID.toString());

        Object jsonIsWaypoint = jsonWaypoint.get("isWaypoint");
        if (jsonIsWaypoint == null) {
            dataError = true;
            BeaconWaypointsReloaded.getPlugin().getLogger().warning(languageManager.getString("missing-attribute") + " \"isWaypoint\"");
        }
        else this.isWaypoint = Boolean.parseBoolean(jsonIsWaypoint.toString());

        if (dataError) {
            BeaconWaypointsReloaded.getPlugin().getLogger().severe(languageManager.getString("missing-attributes"));
        }
        else {
            Object jsonPinned = jsonWaypoint.get("pinned");
            if (jsonPinned == null) {
                BeaconWaypointsReloaded.getPlugin().getLogger().warning(languageManager.getString("pinned-default"));
                this.pinned = false;
            }
            else this.pinned = Boolean.parseBoolean(jsonPinned.toString());

            Object jsonPlayersDiscovered = jsonWaypoint.get("playersDiscovered");
            if (jsonPlayersDiscovered == null) {
                BeaconWaypointsReloaded.getPlugin().getLogger().warning(languageManager.getString("players-discovered-default"));
            }
            JSONArray jsonPlayersDiscoveredArr = (JSONArray) jsonWaypoint.get("playersDiscovered");
            this.playersDiscovered = new ArrayList<>();
            if (jsonPlayersDiscoveredArr != null) {
                for (Object jsonPlayer : jsonPlayersDiscoveredArr) {
                    try {
                        this.playersDiscovered.add(UUID.fromString((String) jsonPlayer));
                    }
                    catch (Exception e) {
                        BeaconWaypointsReloaded.getPlugin().getLogger().severe(languageManager.getString("error-reading-players-discovered"));
                    }
                }
            }
            JSONArray jsonSharedPlayers = (JSONArray) jsonWaypoint.get("sharedPlayers");
            this.sharedPlayers = new ArrayList<>();
            if (jsonSharedPlayers != null) {
                for (Object jsonPlayer : jsonSharedPlayers) {
                    try {
                        this.sharedPlayers.add(UUID.fromString((String) jsonPlayer));
                    }
                    catch (Exception e) {
                        BeaconWaypointsReloaded.getPlugin().getLogger().severe(languageManager.getString("error-reading-shared-player"));
                    }
                }
            }
        }
    }

    /**
     * @return name
     */
    public String getName() {
        return this.name;
    }

    /**
     * @return lowerCaseName
     */
    public String getLowerCaseName() {
        return this.name.toLowerCase();
    }

    /**
     * @param name
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * @return worldName
     */
    public String getWorldName() {
        return this.coord.getWorldName();
    }

    /**
     * @return coord
     */
    public WaypointCoord getCoord() {
        return this.coord;
    }

    /**
     * @param coord
     */
    public void setCoord(WaypointCoord coord) {
        this.coord = coord;
    }

    /**
     * @return material
     */
    public Material getIcon() {
        return this.icon;
    }

    /**
     * @param material
     */
    public void setIcon(Material material) {
        Material newMaterial = Material.getMaterial(material.toString());
        if (newMaterial != null)
            this.icon = material;
    }

    /**
     * @return ownerUUID
     */
    public UUID getOwnerUUID() {
        return this.ownerUUID;
    }

    /**
     * @param ownerUUID
     */
    public void setOwnerUUID(UUID ownerUUID) {
        this.ownerUUID = ownerUUID;
    }

    /**
     * @return isWaypoint
     */
    public boolean isWaypoint() {
        return this.isWaypoint;
    }

    /**
     * @param isWaypoint
     */
    public void setIsWaypoint(boolean isWaypoint) {
        this.isWaypoint = isWaypoint;
    }

    /**
     * Returns whether this waypoint is pinned in the public list
     * @return pinned
     */
    public boolean isPinned() {
        return pinned;
    }

    /**
     * Sets whether this waypoint is pinned in the public list
     * @param pinned
     */
    public void setPinned(boolean pinned) {
        this.pinned = pinned;
    }

    /**
     * @return 0 if beacon cannot be teleported to, 1 if it is able to be teleported to, returns y-coordinate of bedrock if there is bedrock above the beacon
     */
    public int getBeaconStatus() {
        int isActive = 1;

        Location beaconLoc = this.coord.getLocation();
        // Unavailable is not absent. Callers validate on use before deciding to remove data.
        if (beaconLoc.getWorld() == null
                || beaconLoc.getBlockY() < beaconLoc.getWorld().getMinHeight()
                || beaconLoc.getBlockY() >= beaconLoc.getWorld().getMaxHeight()
                || !beaconLoc.getWorld().isChunkLoaded(beaconLoc.getBlockX() >> 4, beaconLoc.getBlockZ() >> 4))
            return 0;

        //check if beacon is there
        if (beaconLoc.getWorld().getBlockAt(beaconLoc).getType() != Material.BEACON)
            isActive = 0;

        if (isActive != 0) {
            //check if there are pyramid blocks under the beacon
            for (int blockX = beaconLoc.getBlockX() - 1; blockX <= beaconLoc.getBlockX() + 1; blockX++) {
                for (int blockZ = beaconLoc.getBlockZ() - 1; blockZ <= beaconLoc.getBlockZ() + 1; blockZ++) {
                    Material baseBlockType = Objects.requireNonNull(beaconLoc.getWorld()).getBlockAt(blockX, beaconLoc.getBlockY() - 1, blockZ).getType();
                    // Thay thế VersionWrapper cũ rích bằng Tag API siêu mượt
                    if (!Tag.BEACON_BASE_BLOCKS.isTagged(baseBlockType)) {
                        isActive = 0;
                        break;
                    }
                }
            }
        }

        if (isActive != 0) {
            //check if there are opaque blocks above the beacon
            for (int blockY = beaconLoc.getBlockY() + 1; blockY < Objects.requireNonNull(beaconLoc.getWorld()).getMaxHeight(); blockY++) {
                Block block = beaconLoc.getWorld().getBlockAt(beaconLoc.getBlockX(), blockY, beaconLoc.getBlockZ());
                if (block.getType() != Material.AIR && block.getType() != Material.VOID_AIR) {
                    if (block.getType() == Material.BEDROCK)
                        return blockY;
                    else {
                        isActive = 0;
                        break;
                    }
                }
            }
        }

        return isActive;
    }

    /**
     * Adds a player to the list of players that have discovered this waypoint
     * @param player
     */
    public void addPlayerDiscovered(Player player) {
        this.playersDiscovered.add(player.getUniqueId());
    }

    /**
     * Checks if a player has discovered this waypoint
     * @param player
     * @return True if the player has discovered this waypoint, false if not
     */
    public boolean playerDiscoveredWaypoint(Player player) {
        return this.playersDiscovered.contains(player.getUniqueId());
    }

    /**
     * Returns a list of UUIDs for players who discovered this waypoint
     * @return playersDiscovered
     */
    public ArrayList<UUID> getPlayersDiscovered() {
        return playersDiscovered;
    }

    /**
     * Sets the list of UUIDs for players who discovered this waypoint
     * @param playersDiscovered
     */
    public void setPlayersDiscovered(ArrayList<UUID> playersDiscovered) {
        this.playersDiscovered = (ArrayList<UUID>) playersDiscovered.clone();
    }

    /**
     * Gives a player access to this waypoint if private
     * @param uuid
     */
    public void givePlayerAccess(UUID uuid, String username) {
        WaypointManager waypointManager = BeaconWaypointsReloaded.getWaypointManager();
        if (waypointManager.getPlayer(uuid) == null)
            waypointManager.addPlayer(uuid, username);
        if (!this.sharedPlayers.contains(uuid))
            this.sharedPlayers.add(uuid);
    }

    /**
     * Revokes a player's access to this waypoint if private
     * @param uuid
     */
    public void removePlayerAccess(UUID uuid) {
        this.sharedPlayers.remove(uuid);
    }

    /**
     * Checks if a player has been given access to this waypoint if private
     * @param uuid
     * @return Whether the player has access to this waypoint
     */
    public boolean sharedWithPlayer(UUID uuid) {
        return this.sharedPlayers.contains(uuid);
    }

    /**
     * Returns a list of UUIDs for players who have access to this waypoint if private
     * @return
     */
    public ArrayList<UUID> getSharedPlayers() {
        return this.sharedPlayers;
    }

    /**
     * Sets the list of UUIDs for players who have been given access to this waypoint if private
     * @param sharedPlayers
     */
    public void setSharedPlayers(ArrayList<UUID> sharedPlayers) {
        this.sharedPlayers = (ArrayList<UUID>) sharedPlayers.clone();
    }

    /**
     * @return jsonWaypoint
     */
    public JSONObject toJSON() {
        JSONObject jsonWaypoint = new JSONObject();
        jsonWaypoint.put("name", this.name == null ? null : this.name);
        jsonWaypoint.put("x", this.coord == null ? null : String.valueOf(this.coord.getX()));
        jsonWaypoint.put("y", this.coord == null ? null : String.valueOf(this.coord.getY()));
        jsonWaypoint.put("z", this.coord == null ? null : String.valueOf(this.coord.getZ()));
        jsonWaypoint.put("world", this.coord == null ? null : this.coord.getWorldName());
        jsonWaypoint.put("icon", this.icon == null ? null : this.icon.toString());
        jsonWaypoint.put("ownerUUID", this.ownerUUID == null ? null : this.ownerUUID.toString());
        jsonWaypoint.put("isWaypoint", String.valueOf(this.isWaypoint));
        jsonWaypoint.put("pinned", String.valueOf(this.pinned));
        JSONArray jsonPlayersDiscovered = new JSONArray();
        if (this.playersDiscovered != null) {
            for (UUID uuid : this.playersDiscovered)
                jsonPlayersDiscovered.add(uuid.toString());
        }
        jsonWaypoint.put("playersDiscovered", jsonPlayersDiscovered);
        JSONArray jsonSharedPlayers = new JSONArray();
        if (this.sharedPlayers != null) {
            for (UUID uuid : this.sharedPlayers)
                jsonSharedPlayers.add(uuid.toString());
        }
        jsonWaypoint.put("sharedPlayers", jsonSharedPlayers);
        return jsonWaypoint;
    }

    public Waypoint clone() {
        Waypoint clonedWaypoint = new Waypoint(this.ownerUUID, this.coord);
        clonedWaypoint.setName(this.name);
        clonedWaypoint.setIcon(this.icon);
        clonedWaypoint.setIsWaypoint(this.isWaypoint);
        clonedWaypoint.setPinned(this.pinned);
        clonedWaypoint.setPlayersDiscovered(this.playersDiscovered);
        clonedWaypoint.setSharedPlayers(this.sharedPlayers);
        return clonedWaypoint;
    }
}