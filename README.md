# Freelook

A [Stein Loader](https://github.com/Stein-Project) mod for Minecraft 1.8.9: hold a key and the camera turns around
you, while you keep facing and walking the same way. Let go and the view is yours again.

- **Only the view moves**: the mouse turns the camera instead of you. Where you look, aim and walk, what you hit and
  what the server receives stay exactly as they were.
- **Hold or toggle**: hold the key (Left Alt by default) to look around, or press it to turn freelook on and off.
  The key can be changed in the Panel or in the game's Controls.
- **Camera**: third person from behind, from the front, or the view you are already in.
- **Mouse**: your own sensitivity, inverted mouse and smooth camera, plus an option to invert up and down for the
  camera only. Up and down stop where the game stops them.
- **Crosshair and hand**: the crosshair hides while you look around (optional), and the first-person hand never
  follows the camera. Name labels and particles face the camera.
- **Smooth return** (optional): the camera glides back behind you instead of jumping.
- Servers can turn freelook off (`freelook`); it then ends at once.

## Download

The [Stein Client](https://stein-project.github.io/downloads/) installs and updates it for you.
By hand: download `Freelook.steinmod` from the [latest release](https://github.com/Stein-Project/freelook-mod/releases/latest),
put it in `.minecraft/mods` and play with the **Stein Loader** profile.

## Building

You need **JDK 25 or newer**.
The [Stein SDK](https://github.com/Stein-Project/sdk) Gradle plugin prepares Minecraft 1.8.9 for compiling the
first time, from your own installation or from Mojang.

```sh
./gradlew build            # build/libs/Freelook.steinmod (also checks the formatting)
./gradlew spotlessApply    # format the code (google-java-format, AOSP style) and add the licence header
./gradlew installMod       # build and copy into .minecraft/mods
```

Before a Stein SDK release (developing the SDK and the mod together), build against a local SDK: in a clone of
[sdk](https://github.com/Stein-Project/sdk) run `./gradlew build publishPlugin`, then here
`./gradlew build -Pstein.sdkDir=<path to that clone>` (the plugin comes from its `build/maven-repo`, the SDK from
its `build/sdk/stein-sdk.jar`).

## Contributing

Bug reports, ideas and pull requests are welcome. Read the
[contributing guide](https://github.com/Stein-Project/.github/blob/main/CONTRIBUTING.md) first; your first pull
request asks you to sign the [CLA](https://github.com/Stein-Project/.github/blob/main/CLA.md). For a change to this
mod, also check in the game on both Vulkan and OpenGL that the player's rotation never changes while freelook is on
(F3 shows the facing), that the camera orbits and stops at walls like the game's third person, and that it ends at
once when a server turns it off.

Releases are made by the maintainer: a `v<version>` tag, with `changelog/<version>.en_US.md` (and optionally
`.pt_BR.md`) written first. Each stable release carries the mod's index, `steinmods.json` (see
`.github/workflows/release.yml`).

## Licence

Freelook is licensed under the [Mozilla Public License 2.0](LICENSE). Third-party notices are in [NOTICE](NOTICE).
The Stein name and logo are not covered by the licence: see the
[trademark policy](https://github.com/Stein-Project/.github/blob/main/TRADEMARK.md).

Stein is not an official Minecraft product. It is not approved by or associated with Mojang or Microsoft.

Created by [Breno Xavier](https://github.com/brenoxavier).
