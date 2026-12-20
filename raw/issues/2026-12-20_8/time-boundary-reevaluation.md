# Issue #8: 前面イベントなしのルール再判定

- 日付: 2026-12-20
- 対象: GitHub Issue #8、`MonitorService` と `ForegroundUsageTracker`
- 起点: `c4e5659dd7f2b362190383ed3d77f0451d4d93e1b3bbf0d37ac9212b21481a35`
- 根拠: `app/src/main/java/jp/bundai223/tvscreentime/MonitorService.kt`、`app/src/main/java/jp/bundai223/tvscreentime/core/ViewingRules.kt`、`app/src/test/java/jp/bundai223/tvscreentime/core/ViewingRulesTest.kt`、`docs/DESIGN.md` §4.1、`tests/features/viewing_limits.feature`

## 確認した事実と判断

`MonitorService` は画面点灯中に1秒ごとに現在の前面パッケージを再判定し、既存の `ForegroundUsageTracker` で直前区間を精算した後、既存の `ViewingRules` と当日台帳で再判定する。これにより前面切替のない日次上限到達、日付変更、夜間開始・終了、一時解除期限を扱う。判定結果のブロック状態は次区間の集計へ反映する。

画面消灯時には直前区間を確定して前面状態を消し、タイマーは画面消灯中に区間を加算しない。画面状態保存では既存の一時解除期限を保持する。集計値は既存の `ViewingProgressStore` で保存される。

## 検証結果

- `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ANDROID_HOME=/tmp/tvs-issue3/sdk ./gradlew :app:assembleDebug :app:testDebugUnitTest` 成功。
- JVM テスト31件成功。日次上限到達、午前0時での日別台帳切替、夜間開始・終了、一時解除期限の境界を含む。
- Gradle は SDK XML v4 に対しツールがv3までとする警告を出したが、ビルドとテストは成功。
- 実機操作は未実施。画面イベントとタイマーの Android 実行順序、およびブロック画面連携は後続で確認する。

## 未解決事項

この変更はルール再判定と集計接続までであり、ブロック画面の表示・自動解除 UI は Issue #8 の後続範囲。
