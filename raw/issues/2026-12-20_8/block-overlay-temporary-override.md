# Issue #8: ブロック画面から一時解除を開始

- 日付: 2026-12-20
- 対象: GitHub Issue #8、Issue #7、`MonitorService`、`MainActivity`
- 起点: `e8b7c77`
- 根拠: `app/src/main/java/jp/bundai223/tvscreentime/MonitorService.kt`、`app/src/main/java/jp/bundai223/tvscreentime/MainActivity.kt`、`app/src/main/java/jp/bundai223/tvscreentime/core/ViewingRules.kt`、`tests/features/temporary_override.feature`

## 確認した事実と判断

ブロック overlay に D-pad で選択できる「一時解除」を追加し、既存 `MainActivity` の認証と15分・30分・1時間・その日は無制限の四択を起動する。解除選択後は既存 `ViewingProgressStore` に絶対期限と日別台帳を保存し、MainActivity を閉じて対象アプリへ戻す。キャンセル時は期限を保存せず、対象アプリの前面イベントから監視サービスがルールを再判定してブロックを戻す。

認証キャンセル時にも同じ復帰処理を通すため、認証ダイアログのキャンセルを dismiss ではなく cancel として扱う。認証失敗時は期限を変更せず、入力再試行を許可する。復帰した対象アプリの前面イベントでは、サービスが古いインメモリ期限を使わず永続台帳から解除期限を再取得してから前面状態を切り替える。

## 検証結果

- JDK 17 と `/tmp/tvs-issue3/sdk` で `:app:assembleDebug` と `:app:testDebugUnitTest` が成功。
- JVM テストでキャンセル・認証失敗に相当する未保存状態では日次上限と夜間帯のブロックが維持されること、30分期限中は解除され期限到達時は夜間帯で再ブロックされることを確認。
- `temporary_override.feature` にキャンセル・誤認証と、認証後の期限保存・再ブロックの Android TV シナリオを追加。実機シナリオは未実施。
- `git diff --check` は成功。

## 未解決事項

Android TV 実機での D-pad 操作、認証後に元の対象アプリへ戻る順序、キャンセル後の再入場、期限切れの実画面動作は未確認。認証失敗中は入力画面に留まり、解除期限は保存されない。

## 関連

- [Issue #7](https://github.com/bundai223/tv-screentime/issues/7)
- [Issue #8](https://github.com/bundai223/tv-screentime/issues/8)
- [設計](../../../docs/DESIGN.md)
- [一時解除シナリオ](../../../tests/features/temporary_override.feature)
