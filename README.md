# Moi Client

Client-side Fabric mod for Minecraft 1.21.11. The mod provides a Moi menu and an
automatic Litematica build controller.

## Requirements

- Minecraft 1.21.11 and Java 21
- Fabric Loader 0.18.4 or newer
- Fabric API build for Minecraft 1.21.11
- For automatic building: Baritone Fabric/API, Litematica, and MaLiLib builds
  compatible with Minecraft 1.21.11

Baritone, Litematica, and MaLiLib are optional at launch and are not bundled in
the Moi JAR. Moi reports missing integrations in the building screen and when
you try to start a build. Use mutually compatible versions of those mods.

## Features

- Press **V** to open the menu.
- Press **B** to pause or resume an automatic build.
- Choose an enabled schematic placement from Litematica, inspect progress and
  missing materials, then start, pause, resume, or stop the Baritone build.
- The scanner waits for relevant world and schematic chunks to be loaded and
  stops on death or a world change.
- **Keep existing blocks** prevents Baritone from replacing non-air blocks;
  those blocks are treated as satisfied in the progress and materials display.
- Configure a horizontal circle with a radius from 1 to 128 blocks and a
  player-position center. The outline can be red or green. Normal container,
  door, and switch interactions remain available.
- Circle-limited Baritone builds require the Baritone API selection interface.
  The selected region and `buildOnlySelection` restriction remain active for
  the entire build and are restored when it ends. If that safe interface is not
  available, Moi refuses the circle-limited build rather than dropping the
  boundary. Baritone may pause if a required scaffold would be outside it.
- The **Auto mine** and **Fast mine** menu items are currently UI-only; they do
  not activate mining behavior.

Use automated building only in single-player or where permitted by the server.

## Build and tests

The Gradle Wrapper is included; a separate Gradle installation is not needed.
Use JDK 21:

```bash
./gradlew clean
./gradlew test
./gradlew build
```

The installable remapped JAR is:

```text
build/libs/moi-client-1.0.0.jar
```

Do not install a `-dev.jar` or the sources JAR.

## Install

1. Install Fabric Loader for Minecraft 1.21.11.
2. Install the matching Fabric API.
3. If you want automatic building, also install compatible Fabric versions of
   Baritone, Litematica, and MaLiLib.
4. Put `moi-client-1.0.0.jar` in the instance's `mods` directory and launch the
   Fabric profile.
5. Press **V**, open **Auto build**, and select a loaded Litematica placement.

## Download from GitHub Actions

After a push, open the repository's **Actions** tab and select the successful
**Build Moi Client** run. Download the `moi-client-1.0.0` artifact and extract
the ZIP; it contains the installable remapped JAR.
