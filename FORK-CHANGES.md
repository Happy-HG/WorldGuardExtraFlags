# Fork changes (Happy-HG)

This branch is WorldGuardExtraFlags 4.1.4 (upstream commit `84e41c5` "Release 4.1.4", aromaa/WorldGuardExtraFlags, MIT)
with two fixes for Paper 1.20.5+ servers. Date: 2026-12-14.

4.1.4 is kept as the base because later upstream releases changed bypass handling we depend on. If you can use the
current upstream release, prefer it: it already contains its own fix for the potion issue below.

## Changes vs upstream 4.1.4

1. **give-effects: drunk potions** - `org.bukkit.potion.Potion` was removed from the Bukkit API in 1.20.5, so drinking
   a potion in a `give-effects` region threw `NoClassDefFoundError`. The effects now come from
   `PotionMeta#getBasePotionType`. New module `Compat` (class `compat.PaperCompat`), compiled against paper-api and
   shaded into the plugin jar.
2. **walk-speed: no speed carried over after teleports** - the server sends a changed `movement_speed` attribute only
   from the entity tracker, so after a teleport into unloaded chunks the client kept the region speed until the
   chunks had loaded. After `setWalkSpeed` the plugin now sends the player's own attribute at once
   (`PaperCompat.syncMovementSpeed`, reflection on the Mojang-mapped server classes; logs once and falls back to the
   old behaviour if they are not found).

## Build

The reactor is built with JDK 8 like the 4.1.4 release; the `Compat` module needs a JDK 21+ javac (it compiles with
`release 8` against paper-api):

    JAVA_HOME=/path/to/jdk8 mvn -B -DskipTests -Dcompat.javac=/path/to/jdk-21+/bin/javac package

Some repositories referenced by the 2020 poms are offline; map them to their current hosts in your Maven
`settings.xml` (sk89q -> maven.enginehub.org, dmulloy2 -> repo.dmulloy2.net, ess -> ci.ender.zone). The `fawe-api`
compile dependency (`com.boydti:fawe-api:18.07.27`) is no longer published; any FAWE legacy API jar of that era
installed under those coordinates works for compiling.
