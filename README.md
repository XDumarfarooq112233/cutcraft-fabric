# Cut & Craft (Fabric, Minecraft 26.2)

**Status: never compiled or run.** Needs Java 25, Fabric Loader 0.19.3+ and Fabric API 0.156.0+26.2.

## Compile in the browser (nothing to install)
1. Create a new GitHub repository.
2. Upload everything in this folder (Add file > Upload files). Check that
   `.github/workflows/build.yml` arrived; hidden folders are often skipped. If it is missing,
   use Add file > Create new file, type that path as the name and paste the contents.
3. Open the Actions tab and wait for `build`. Download the `cutcraft-jar` artifact and unzip it.
4. Put the jar and Fabric API in your `mods` folder.

## Compile locally
With JDK 25 and Gradle 9.5.1 installed: `gradle build` (jar in `build/libs/`) or `gradle runClient`.

## Changes
- Time Stretch now stops time: right-click to stop, right-click again (or wait 30s) to resume.
- Zoom Tool: mob death loot scales with mob size.
- Selection Tool: carried blocks and mobs sync every tick.

Controls, recipes and limits are the same as the NeoForge version's README.
