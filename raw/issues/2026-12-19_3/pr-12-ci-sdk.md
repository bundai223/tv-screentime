# PR #12 の Android SDK セットアップ

- 対象日 2026-12-19、[PR #12](https://github.com/bundai223/tv-screentime/pull/12)、[Issue #3](https://github.com/bundai223/tv-screentime/issues/3)。
- head `e000fac` の [Android 実行 50488797638](https://github.com/bundai223/tv-screentime/actions/runs/50488797638) では checkout v6 と JDK のセットアップが成功した。
- Android SDK の準備では `android-actions/setup-android@v3` が既定の `sdkmanager tools` を呼び、`Failed to find package 'tools'` で終了した。[setup-android v3 の入力定義](https://github.com/android-actions/setup-android/blob/v3/action.yml)。
- `packages` に `platform-tools`、`platforms;android-37.0`、`build-tools;36.0.0` を明示し、セットアップアクションで必要な SDK パッケージをインストールする。
