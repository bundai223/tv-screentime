# Issue #7: 一時解除と使用量の永続化

- 日付: 2026-12-20
- 対象: #7、`ViewingProgressStore`、`UsageLedger`
- 判断: `KeyValueStore` にローカル日付別の ISO-8601 Duration と絶対解除期限を保存する。再起動時に現在時刻を進めて期限を再計算せず、期限経過分の使用時間も推定しない。
- 実装: 復元は日付別台帳を保持し、現在日付は `now` と指定 ZoneId から判定する。期限が復元時刻以前なら解除状態を復元しない。
- 検証: Homebrew OpenJDK 17.0.21.1、`ANDROID_HOME=/tmp/tvs-issue3/sdk` で `./gradlew :app:assembleDebug :app:testDebugUnitTest` 成功。`git diff --check` 成功。
- 未確認: Android SharedPreferences 上での端末再起動を含む統合・実機動作。CI は PR 後に確認する。
