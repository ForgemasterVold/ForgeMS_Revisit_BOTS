# ForgeMS client branding pass

## Scope

This pass adds a branded Windows entry point while preserving the known-good
Kaentake/MapleStory client. `ForgeMS.exe` is a self-contained .NET 8 Windows
bootstrapper. It displays the ForgeMS loading art, then starts the unchanged
`Kaentake.exe` from the same directory. It forwards command-line arguments and
uses the native client's directory as its working directory.

This design intentionally avoids native executable, DLL, memory-patch, and WZ
replacement work. The native client remains available as a rollback target.
After launch, a bounded runtime monitor looks for the v83 `MapleStoryClass`
window and changes only that window's caption to `ForgeMS`; it does not patch
the executable or alter gameplay packets.

## Branding assets

- `tools/ForgeMS.ClientBootstrap/Assets/forgems-mushroom-hammer.png` is the
  source artwork for the ForgeMS icon.
- `tools/ForgeMS.ClientBootstrap/Assets/forgems-mushroom-hammer.ico` contains
  16, 24, 32, 48, 64, 128, and 256 pixel PNG icon frames.
- `tools/ForgeMS.ClientBootstrap/Assets/ForgeMSLoading.mp4` is the supplied
  60-second H.264 forge/anvil/ember animation. Its container brand was safely
  remuxed to an MP4-compatible header without re-encoding the video. The
  bootstrap plays the first 15 seconds while the native client initializes.
- `tools/ForgeMS.ClientBootstrap/Assets/ForgeMSLoading.bmp` is the fallback
  dark forge, anvil, and ember loading screen if Windows media playback fails.
- The bootstrap project embeds the ICO as its Windows application icon and
  copies the BMP beside the published executable.

The final published entry point is `ForgeMS.exe`. The launcher manifest and
settings, plus the Admin Console launch bridge, now target that executable.
The manifest also keeps `Kaentake.exe` as a managed native dependency, so a
partial extraction cannot appear healthy while the bootstrap target is absent.
The native `Kaentake.exe` remains beside it and is not removed or modified.
The bootstrap accepts the MP4 from either `Assets/ForgeMSLoading.mp4` (the
published-project layout) or `ForgeMSLoading.mp4` beside the client executable
(the full-client overlay layout). It applies the same two-layout lookup to the
fallback BMP.

The Windows icon for the branded entry point is embedded in `ForgeMS.exe` and
also shipped as `ForgeMS.ico`. The native MapleStory window may still retain
its original process icon because changing that PE/WZ resource would require a
separate native patch; the safe runtime change made here is the `ForgeMS`
window caption described above.

## Login screen boundary

The clean client stores login UI in the binary WZ assets, primarily:

- `UI.wz/MapLogin.img.xml`
- `UI.wz/Login.img.xml`
- `UI.wz/Logo.img.xml`
- `Map.wz/Obj/login.img.xml`

The ForgeMS artwork supplied for the login page is staged as
`src/main/resources/forgems/forgems-login-test-art.png`. A separate 4:3,
800x600 background composition that leaves the right-center clear for the
native login controls is staged as
`src/main/resources/forgems/forgems-login-background-800x600.png`. Neither
image is injected into the production WZ files in this pass.

There is no verified, scriptable WZ repack pipeline in the current workspace;
the available WZ editor is GUI-oriented. The supplied `log_in.jpg` is now used
as the visual reference for the staged 800x600 concept, but it is not injected
into the production WZ files. Editing or replacing `UI.wz`/`Map.wz` without a
verified round-trip would risk the clean Kaentake baseline, so login-screen
replacement remains a documented next step.

## MapleTV

MapleTV changes were not attempted. They are outside the safe first branding
pass and can be addressed after the client baseline is validated.

## Rollback

The pre-branding files were copied into timestamped `20260831-branding-backup-v2`
folders under the clean client and launcher directories. To roll back the
branded launch path, restore the prior launcher settings/manifest and use the
unchanged `Kaentake.exe` directly.

## Manual validation

1. Double-click `ForgeMS.exe` in the client folder and confirm the ForgeMS
   splash appears, followed by the normal Kaentake login screen.
2. Start the same client through the Launcher `FORGE` action.
3. Start it through the Java Admin Console `FORGE` action after restarting the
   server.
4. Confirm the icon in Explorer/taskbar and verify login, character creation,
   and gameplay remain unchanged.

The server JAR and Launcher were compiled successfully before this handoff;
Windows MediaPlayer successfully opened the supplied H.264 clip and reported a
60-second duration. Physical Windows client launch/login testing still belongs
to the operator.
