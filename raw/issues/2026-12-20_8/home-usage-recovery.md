# Issue #8 ホーム使用状況と監視復旧導線

- 日付: 2026-12-20
- 対象: Issue #8 のホーム表示、監視停止状態、アクセシビリティ設定への導線
- Issue: https://github.com/bundai223/tv-screentime/issues/8
- 根拠: `docs/DESIGN.md` §6-7、`tests/features/usage_tracking.feature`、`tests/features/setup_and_recovery.feature`

## 確認した事実

- Issue #8 はホームに当日使用量・日次上限・残り時間・制限状態を表示し、監視無効時に復旧先を案内することを求めている。
- 当日使用量は既存 `ViewingProgressStore.restore(now)` のローカル日付台帳、上限は既存 `policy.dailyLimitMinutes`、制限状態は既存 `LimitActivation.isEffective(SetupState)` を利用できる。
- 自アプリの `MonitorService` がアクセシビリティ設定で無効な場合、既存の `Settings.ACTION_ACCESSIBILITY_SETTINGS` で設定画面を開ける。
- ホームの設定ボタンは監視有効時も表示し、無効時は「監視を再開する」と明示する。無効時は制限を停止中と表示して復帰先を同じ画面に示す。

## 判断

画面は既存 MainActivity にまとめ、集計・制限 API を再利用する。残り時間は0分未満にならない。ホーム復帰時に状態を読み直し、1秒ポーリングは行わない。

## 検証

- `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ANDROID_HOME=/tmp/tvs-issue3/sdk ./gradlew :app:assembleDebug :app:testDebugUnitTest` — 成功。
- `HomeUsageSummaryTest` で使用量が上限を超えた時の残り0分、制限オン表示、監視停止時の状態・復旧案内を検証。
- AQUOS 実機の D-pad 操作、アクセシビリティ設定への遷移、設定から戻った際の再表示は未確認。

## 関連ファイル

- `app/src/main/java/jp/bundai223/tvscreentime/MainActivity.kt`
- `app/src/main/java/jp/bundai223/tvscreentime/core/HomeUsageSummary.kt`
- `app/src/test/java/jp/bundai223/tvscreentime/core/HomeUsageSummaryTest.kt`
- `tests/features/usage_tracking.feature`
