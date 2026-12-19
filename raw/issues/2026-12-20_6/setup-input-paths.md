# Issue #6: setup input paths and authenticated activation

- Date: 2026-12-20
- Scope: setup/list UI paths, target app selection, explicit limit activation/deactivation, authenticated changes.
- Sources: [Issue #6](https://github.com/bundai223/tv-screentime/issues/6), [design](../../../docs/DESIGN.md), [setup and recovery scenarios](../../../tests/features/setup_and_recovery.feature).

## Findings and implementation

The setup list already showed credentials, target apps, schedule, and accessibility completion, but unfinished rows had no navigation. Target app selection and a global off control were absent. The target-app completion bit was independent of any actual selected package.

The list now routes unfinished credential, app, schedule, and accessibility rows to the relevant input or Android accessibility settings. Apps with either `CATEGORY_LAUNCHER` or `CATEGORY_LEANBACK_LAUNCHER` are listed through `PackageManager.queryIntentActivities`; the manifest declares both intent queries for Android package visibility. Selected package names are saved under `policy.targetApps`, and setup readiness is derived from a non-empty saved selection. App selection is committed only after authentication when a passcode exists; cancelling or failing authentication leaves preferences untouched. Saving a daily limit or changing either time immediately marks the schedule row complete and refreshes the activation label.

The limit control now represents both on and off states. Turning it on is rejected until setup requirements are complete; either direction requires passcode authentication once a passcode exists. The persisted request remains distinct from effective readiness, so missing accessibility suspends enforcement without preventing a later authenticated turn-off.

## Verification

- `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ANDROID_HOME=/tmp/tvs-issue3/sdk ./gradlew :app:assembleDebug :app:testDebugUnitTest` passed.
- `git diff --check` passed.
- The JVM test suite passed; it does not exercise package enumeration or D-pad behavior on a TV device.
- AQUOS remote-control navigation and physical-device package enumeration were not tested. Reinstallation behavior was not tested.
- The work verifies the setup and policy input surface only; runtime enforcement and full device acceptance remain separate validation scopes.
