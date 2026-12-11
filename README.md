## ⚠️ Disclaimer
I'm not a professional developer, just a regular person coding with the help of AI.

This project may not follow best practices and could contain bugs.
> **This project is a fork of [BeaconWaypoints](https://github.com/energy-sync/BeaconWaypoints), originally created by energy-sync.**
# Beacon Waypoints Reloaded

**[Download on Modrinth](https://modrinth.com/plugin/beacon-waypoints-reloaded)**

### This plugin gives beacons extra functionality by letting players use beacons to fast travel between them!

Download the plugin JAR from [Modrinth](https://modrinth.com/plugin/beacon-waypoints-reloaded), put it into your server's `plugins` folder, and start/restart the server.


Supports versions i dont know but it work perfectly in 1.21.11 - 26.2

This plugin uses bStats.

## CI and release notes

GitHub Actions runs CI on pushes to `main`, every pull request (including forks), and manual dispatch. It uses Java 21 and Gradle 8.14.4 installed by `gradle/actions/setup-gradle`; it does not rely on the currently missing wrapper JAR. CI runs the opt-in `validateOnUseTest` harness, `build`, isolated CI guard tests, and `verifyCiArtifact`, which compares Gradle's version with `plugin.yml` inside the built JAR. The default `test` task alone has no tests. See [test coverage and limits](tests/README.md): passing CI is not live server integration or runtime compatibility certification.

To run the same build locally with Java 21 and Gradle 8.14.4 on PATH:

    python3 -B -m unittest discover -s tests/ci -v
    gradle --no-daemon --console=plain --rerun-tasks --no-build-cache --no-configuration-cache -I tests/validate-on-use.gradle -I .github/verify-artifact.gradle validateOnUseTest build verifyCiArtifact

Publishing is separate and manual: Actions → **Publish release notes** → **Run workflow**, select `main`, and enter an existing stable tag such as `v1.1.1`. A maintainer must first create/push that tag at the exact `main` commit selected for dispatch. The workflow never creates a tag or bumps a version; the tag, Gradle version and packaged plugin version must agree. It rebuilds/tests that exact commit before a separate write-permission job rechecks the remote tag and main ancestry, rejects an existing release, and publishes a non-draft, non-prerelease notes-only release (not automatically marked Latest).

The download page is [Beacon Waypoints Reloaded on Modrinth](https://modrinth.com/plugin/beacon-waypoints-reloaded). Before using the release workflow, set the repository Actions variable `VERIFIED_MODRINTH_URL` to `https://modrinth.com/plugin/beacon-waypoints-reloaded`; publishing fails closed while this variable is unset. The project link does not prove that a matching Modrinth version has been uploaded; verify that separately before dispatch. No Modrinth token is required.

No workflow uploads a JAR, Actions artifact, dependency graph or Build Scan, restores/saves a build-output cache, deploys a server, or publishes to Modrinth. Gradle action caching, Gradle build/configuration caches and setup-java caching are disabled. Tool/dependency downloads still occur, and GitHub automatically provides source archives for releases. Only the isolated publish job has `contents: write`; CI and release verification use `contents: read`, with no persisted checkout credentials. Push CI does not publish a release.

## Features
- Create public or private waypoints at beacons
- Configurable icon chooser for waypoints
- Discovery Mode: Players can discover public waypoints by interacting with the beacon and can only teleport between discovered waypoints
- Various payment options for teleportation
- language.yml file for custom translations


## Commands
- /waypoint <name> <public | private> - Create a public or private waypoint for the beacon the player is standing on
- /waypoints reload - Reloads the config
- /waypoint share <player> - share private waypoints with other players


## Demo
https://www.youtube.com/watch?v=-dx9NGfIUa0

[![](http://img.youtube.com/vi/-dx9NGfIUa0/0.jpg)](https://www.youtube.com/watch?v=-dx9NGfIUa0 "Beacon Waypoints Plugin")


Note: Teleportation between beacons requires the beacon to have no blocks inside it, including transparent blocks like glass. Bedrock is an exception, so this plugin will work in the Nether.



## Permissions
- BeaconWaypoints.createWaypoints: Allows players to create waypoints
- BeaconWaypoints.useWaypoints: Allows players to use waypoints
- BeaconWaypoints.usePrivateWaypoints: Allows players to create and teleport to private waypoints
- BeaconWaypoints.breakWaypointBeacons: Allows players to break beacons that have waypoints
- BeaconWaypoints.manageAllWaypoints: Allows players to edit, pin, or remove all public waypoints and corresponding beacons
- BeaconWaypoints.reload: Allows players to reload the config
- BeaconWaypoints.bypass.cost: Allows players to bypass cost (xp or money)


## Configuration
- max-public-waypoints: The maximum amount of public waypoints that can exist at once on the server (default: 100)
- max-private-waypoints: The maximum amount of private waypoints that each player can have (default: 30)
- force-alphanumeric-names: Force waypoint names to be alphanumeric when they are created
- public-waypoint-menu-rows: The number of rows the public waypoint selection menu will show per page, not including the row for page navigation (default: 3, range: 1-5)
- private-waypoint-menu-rows: The number of rows the private waypoint selection menu will show per page, not including the row for page navigation (default: 2, range: 1-5)
- instant-teleport: Activate teleportation as soon as the destination is chosen without a warmup animation (default: false)
- disable-animations: Disable the particle animations when teleporting through a beacon (default: false)
- launch-player: Launch the player when teleporting through a beacon (default: true)
- launch-player-height: The y-level players will launch into the air before teleporting to the destination. Anti-cheat plugins may not allow players to go above a certain height, so adjust this as needed. The minimum value is the world height. (default: 576)
- disable-group-teleporting: By default, beacons teleport anyone standing on top of them. If you want to limit the teleportation to only the player who chooses the destination, set this to true. (default: false)
- allow-beacon-break-by-owner: If the BeaconWaypoints.breakWaypointBeacons permission is disabled for a player, this will still allow them to break a beacon if all waypoints attached to it are owned by them. The owner of a beacon is the player who placed it. (default: true)
- payment-mode: none, xp, or money (default: none)
- xp-cost-per-chunk: The cost per chunk between two waypoints using the XP payment mode (default: 0)
- xp-cost-dimension: The cost to teleport between dimensions using the XP payment mode (default: 0)
- money-cost-per-chunk: The cost per chunk between two waypoints using the money payment mode (default: 0)
- money-cost-dimension: The cost to teleport between dimensions using the money payment mode (default: 0)
- cost-multiplier: A multiplier that affects the cost based on distance. The formula used is cost*(distance^multiplier) (default: 0)
- required-items: a list of items with different properties regarding payment (default: empty)
- banned-items: a list of items that will not allow players to teleport if they are in their inventory (default: empty)
- discover-mode: Enable discovery mode which only allows players to teleport to waypoints they have discovered by interacting with their beacon (default: false)
- allow-all-worlds: Allow waypoints to be created in any world (default: true)
- allowed-worlds: List of worlds that allow waypoints based on folder name if allow-all-worlds is disabled (default: world, world_nether, world_the_end)
- waypoint-icons: List of items that can be used for waypoint icons, the order given here is the same order that will be in the icon picker menu (default includes 111 items)

Note: If WorldEdit is used to delete a beacon, the waypoint will not be deleted. You will need to manually place back the beacon and break it, or use the setblock and fill commands instead.
