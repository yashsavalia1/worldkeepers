# Installing Worldkeepers

The short way is in the [README](../README.md#install-in-three-steps). This page is for everything else.

## What you download

| File | For |
| --- | --- |
| `Worldkeepers-….mrpack` | Playing. The Modrinth App and Prism Launcher open it |
| `Worldkeepers-server-….zip` | Running a server for friends |

The pack file holds our own mod, some settings and a list of links. Your launcher fetches the other mods from where their authors put them, and checks each one. Nearly all lie on Modrinth. TONI's two farming mods lie on GitHub, Ponder and Flywheel on the server of the Create Team.

## Memory

Give the game 4 GB.

- **Modrinth App:** open the instance, then its settings, and look for the memory setting.
- **Prism Launcher:** right click the instance, *Edit*, *Settings*, *Java*, *Maximum memory allocation*: 4096 MB.

## The official Minecraft launcher

This needs Python 3 and the files of this repository together with a built pack, so it is meant for people who build the mod themselves.

1. Create has no file to download. Build it once and put it into `pack/local`, as [the page about the other mods](research/06-companion-mods.md#building-create) says.
2. Run `python3 tools/pack.py`. It builds the mod and the pack.
3. Close the launcher and run `python3 tools/pack.py install <your .minecraft folder>`. It adds a profile called Worldkeepers with the version behind it and leaves the others alone.
4. Open the launcher, choose Worldkeepers and press Play.

## A server

1. Install Java 21 and unpack `Worldkeepers-server-….zip`.
2. Get the [Fabric server launcher](https://fabricmc.net/use/server/) for Minecraft 1.21.1 and save it in the same folder as `fabric-server-launch.jar`. The loader version you need is in `README.txt`.
3. Run `./get-mods.sh` once. It fetches the other mods and checks them.
4. Run `./start.sh`. It stops and asks you to accept the [Minecraft EULA](https://www.minecraft.net/eula) in the file `eula.txt`. Read it and decide for yourself.
5. Run `./start.sh` again. Open port 25565 in your router if friends outside your home should join.

The two scripts are for macOS and Linux. Nobody has tried the server on Windows.

## Updating

1. Make a copy of your worlds: the folder `saves` in the instance.
2. Install the new `.mrpack` as a new instance and copy `saves` into it. Your old instance stays as it was.

What a new version means for old worlds is in the [changelog](../CHANGELOG.md).

## When something goes wrong

| What you see | What helps |
| --- | --- |
| The app warns that the pack is not hosted on Modrinth | That is right, it comes from GitHub. Check that you downloaded it from this repository |
| Firstmark is not there | The world was made without the pack. Make a new one |
| The game is slow | Lower the render distance to 10 under Options, Video Settings. Give the game 4 GB |
| It crashes at the start | Remove mods you added yourself and try again |
| You cannot join your friends | All of you need the same version of the pack |
| You are stuck in the story | Press U, then J, open the quest and choose **I am stuck** |

Nothing helps? Open the tab *Issues* at the top of this repository and write a new one. Say what you did and what happened, and add the file `logs/latest.log` from the instance. Look into it first: it can contain your user name.
