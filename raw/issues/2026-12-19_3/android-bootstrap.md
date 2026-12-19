# Issue #3 Android TV のビルド基盤と Orca 実行記録

- 対象日 2026-12-19、[Issue #3](https://github.com/bundai223/tv-screentime/issues/3)。
- Android の構成は AGP 9.1.1、Gradle Wrapper 9.3.1、JDK 17、SDK 37、minSdk 26。Wrapper に配布 ZIP の SHA-256 を記録した。[AGP の互換性表](https://developer.android.com/build/releases/agp-9-1-0-release-notes)。
- Gherkin の検証環境は [対応表](../../../docs/TESTING.md) に記録した。現在の JVM テストは時計と保存先の差し替えを扱う。

## Orca の起動と完遂

- 前担当の `ctx_c3fd86a38516` は、起動 receipt の `startOptions.launch.requested` と `effective` がともに Codex / `gpt-6-luna` / `medium`。`orca orchestration worker-show --dispatch ctx_c3fd86a38516 --full --json` で確認した。引き継ぎでは作業が途中で2度停止した。今回取得した dispatch の状態で確認できた停止理由は `stopped`。実行時の worker observation は空で、前担当の実行モデルと完遂は確認できなかった。
- 引き継ぎ担当の `ctx_66ea7d6a7af0` では Orca の worker 一覧の実行時観測に Codex / `gpt-6.2-sol` が表示された。reasoning effort は観測できなかった。
- [PR #11 の独立検証コメント](https://github.com/bundai223/tv-screentime/pull/11#issuecomment-7867050895) では、head `e003317` で Codex CLI 0.177.3 を使用。feature/routine は `gpt-6-luna` / `medium`、trail reviewer は `gpt-6-luna` / `high` を指定し、別々の新規セッションで最小タスクを実行していずれも終了コード 0。PR 作成とレビューを行った Orca worker の実行時モデルは `gpt-6.2-sol`。CLI の検証範囲は指定したロールでの直接起動と最小タスクの終了まで。

## ローカル検証

- macOS arm64、OpenJDK 17.0.21.1、SDK 37.0 / Build Tools 36.0.0 で `./gradlew --no-daemon assembleDebug testDebugUnitTest` が成功。40タスクを実行し、JVM テストは2件成功、失敗・エラー・スキップ各0件。SDK XML version 4 の互換性警告が1件出た。
- APK のマニフェストで minSdk 26、targetSdk 37、Leanback の起動 Activity とバナーを確認した。APK にネイティブライブラリを含まない。Gherkin 全18件と対応表が一致し、実機条件を含む13件に `@device` が付いている。
- ADB に接続端末はなく、AQUOS へのインストール、TV ホームからの起動、D-pad の到達性は実機確認待ち。GitHub Actions と独立レビューの結果は PR で確認する。
