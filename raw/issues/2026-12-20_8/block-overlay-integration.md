# Issue #8: 判定結果とブロックオーバーレイの接続

- 日付: 2026-12-20
- 対象: GitHub Issue #8、`MonitorService`、`BlockOverlayState`
- 起点: `f828afb`
- 根拠: `app/src/main/java/jp/bundai223/tvscreentime/MonitorService.kt`、`app/src/main/java/jp/bundai223/tvscreentime/core/ViewingRules.kt`、`app/src/test/java/jp/bundai223/tvscreentime/core/ViewingRulesTest.kt`、`docs/DESIGN.md` §4.1/§7、`tests/features/viewing_limits.feature`

## 確認した事実と判断

`MonitorService` は既存の `ViewingRules` 再判定結果を `TYPE_ACCESSIBILITY_OVERLAY` の全画面 View に接続し、該当理由と解除見込み時刻を表示する。`BlockOverlayState` はブロック開始で一度だけ表示し、継続中は同じ表示を更新、許可状態またはサービス停止で解除するため、1秒ごとの再判定で View が重複しない。

ブロック画面には D-pad でフォーカス可能な「ホームへ戻る」ボタンがあり、決定でホームへ移動する。戻るキーもホームへ送る。ブロック画面の一時解除入口はまだ接続していない。

## 検証結果

- `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ANDROID_HOME=/tmp/tvs-issue3/sdk ./gradlew :app:assembleDebug :app:testDebugUnitTest` 成功。
- `BlockOverlayState` の JVM 回帰テストで初回表示、継続更新、許可時解除、重複のない再表示、サービス停止時解除を確認した。
- Gradle は SDK XML v4 と v3 対応ツールの互換警告を出したが、タスクは成功した。
- 実機操作は未実施。Android TV 上での D-pad/戻る操作、Overlay の表示・解除、ホームから対象アプリへ再入場した際の再判定は実機確認が残る。

## 未解決事項

一時解除 UI の接続と Android TV 実機受け入れ確認は後続作業とする。
