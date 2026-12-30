# MeiloX Mix

Personal Android fork of MeiloX. The default app ID is `com.neoruaa.meilox.mix`.
It has a separate sandbox and login state. Keep the same signing identity for
in-place updates. Upstream APKs do not update this fork.

## Playlists

Open Library → Mixed playlists. In a provider playlist, choose the menu,
multi-select, then the plus button. Select all uses the original detail loader
and honors the current search. The liked songs page also has a copy action.
For an individual online song, use Add to playlist → Copy to mixed playlist.
The car entry is Library → Mixed playlists → playlist → track.

The app stores ordered provider IDs, track IDs and display metadata in
`noBackupFilesDir/mixed-playlists.json`. It does not save audio, playback
URLs or login credentials in the mix file. A song needs a functioning source
and the corresponding playback rights. Removing or reordering entries never
writes to the source playlist. Repeated copies skip the same source and track
ID. Copies do not follow future edits to the original.

Export before clearing data, uninstalling or changing phones. The JSON backup
contains listening preferences. Keep it private. Import merges by playlist UUID,
appends missing songs in backup order and preserves the current title and order.
Importing an older backup may restore songs removed since it was exported.

## Updating from upstream

Keep the upstream remote pointing to https://github.com/MeiloX/MeiloX.git and
use origin for the personal fork. Keep personal changes on mixed-playlists.
Start from a clean worktree. Create a temporary integration branch for updates.

```sh
git switch mixed-playlists
git fetch upstream --tags
git switch -c integrate-<upstream-short-sha>
git merge --no-ff upstream/main
```

Resolve conflicts on the integration branch. Check the independent application
ID, source picker, selection toolbar, library and AndroidAutoLibrary hooks.
Use a sibling checkout of https://github.com/NEORUAA/Glasmio.git at
`00fed6860c63d0ff6fbe2ac616367971659a71d1` in ../Glasmio.
The published 0.1.6 build lacks required upstream components.
Use the Gradle wrapper with JDK 21 and the Android SDK required by upstream.
Use gradlew.bat on Windows.

```sh
./gradlew -Pglasmio.source=true :app:testDebugUnitTest --tests 'com.ljyh.mei.mix.*' :app:assembleDebug
./gradlew -Pglasmio.source=true -Pmei.applicationId=com.neoruaa.meilox.test :app:assembleDebug :app:assembleDebugAndroidTest
```

Save the personal APK before building the isolated test pair. Only install the
test pair on a disposable emulator. Run the instrumentation method
`com.ljyh.mei.playback.PlaybackQueueIntegrationTest#carMixedPlaylistKeepsSourceIdentityAndSelectionAcrossPages`.
Also run `com.ljyh.mei.mix.MixScreenTest` on that isolated package.
The car test uses synthetic entries and checks the selected item and its queue.
Verify physical Android Auto separately, including discovery, switching
sources, skipping tracks and resumption. Check backup round-trip and restore
on a disposable install before upgrading the personal copy. After validation,
fast-forward mixed-playlists to the integration branch. Do not force push.
Keep upstream license, attribution and source notices.
