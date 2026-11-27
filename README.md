# Melon Planter (Fabric, Minecraft 1.21.8)

A client-side mod. Press **G** to toggle it on or off (you'll see "Melon Planter: ON/OFF" above your hotbar).
While it's on and you have melon seeds in your hand, offhand, or hotbar, it plants them on the closest
empty farmland within your normal reach, about 5 per second. It only clicks blocks you could click yourself.

You can rebind G under Options > Controls > Key Binds > Melon Planter.

## Build the .jar (one time, about 5 minutes)

1. Install **Java 21** (JDK) if you don't have it: https://adoptium.net (pick Temurin 21, JDK).
2. Unzip this folder, open a terminal in it, and run:
   - Windows: `gradlew.bat build`
   - Mac/Linux: `./gradlew build`
   The first run downloads Minecraft and the Fabric tools, so it takes a while.
3. Your mod is `build/libs/melon-planter-1.0.0.jar`
   (ignore the one ending in `-sources.jar`).

## Install

1. Install Fabric Loader for 1.21.8: https://fabricmc.net/use/installer/
2. Put these in your `.minecraft/mods` folder:
   - `melon-planter-1.0.0.jar`
   - Fabric API for 1.21.8: https://modrinth.com/mod/fabric-api
3. Launch the "fabric-loader-1.21.8" profile and join your server.

## Tweaks

In `src/client/java/com/example/melonplanter/MelonPlanterClient.java`:
- `TICKS_BETWEEN_PLANTS = 4`: raise it (for example to 8 or 10) to plant more slowly if the server's anti-cheat complains.
- `GLFW.GLFW_KEY_G`: the default toggle key.

Then build again.

## If the build fails on version numbers

Check https://fabricmc.net/develop/ for Minecraft 1.21.8 and copy the
yarn / loader / loom / fabric API versions it shows into `gradle.properties`.
