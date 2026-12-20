---
title: 視聴ルールと日次集計の境界
genre: architecture
summary: 午前0時の集計切替と夜間制限の終了を組み合わせて解除時刻を求める。
updated: 2026-12-20
confidence: medium
status: active
sources:
  - raw/issues/2026-12-19_5/viewing-rules-verification.md
  - raw/issues/2026-12-20_7/progress-persistence.md
  - raw/issues/2026-12-20_7/override-choice-ui.md
  - raw/issues/2026-12-20_8/time-boundary-reevaluation.md
  - raw/issues/2026-12-20_8/block-overlay-integration.md
  - raw/issues/2026-12-20_8/block-overlay-temporary-override.md
---

# 視聴ルールと日次集計の境界

日次上限に達したアプリは午前0時に日次条件から外れる。午前0時が夜間帯に入る場合、事前に表示する解除時刻は夜間帯の終了とする。

集計の対象判定と台帳を独立させることで、対象から外したアプリがその日の合計に加えた時間を維持できる。警告済みの日付は呼び出し元で保管し、判定に渡す。

Java 17 の JVM テストでルールを検証済み。ブロック画面は `MonitorService` から Accessibility overlay に接続した。表示と解除は JVM 状態テスト済みだが、実機の操作確認は未実施。

日別使用量と一時解除期限は `KeyValueStore` に保存できる。再起動時は日別値を復元し、停止時間を集計しない。解除期限は絶対時刻を保持し、期限切れなら解除状態を復元しない。JVM テストは保存・復元、午前0時の新旧日別内訳、期限境界を確認する。Android SharedPreferences を介した実機再起動は未確認。

一時解除は既存のパスコード認証後に15分・30分・1時間・その日は無制限から選べる。選択時に日別台帳を保ったまま絶対期限を保存し、時間指定は日付をまたいでも指定時間を維持する。「その日は無制限」は次のローカル午前0時で終了する。ブロック画面の D-pad 入口から既存認証・四択へ接続し、キャンセルでは期限を保存せず、成功時は保存して対象アプリへ戻る。監視サービスは復帰イベントで永続化された期限を再取得してルールを再判定する。キャンセル・未保存状態のブロック維持、保存期限中の許可、期限到達後の夜間再ブロックは JVM テスト済み。Android TV でのリモコン操作、対象アプリへの復帰順序、再入場の実機確認は未実施。

`MonitorService` は点灯中に1秒ごとに現在の前面パッケージを再判定し、直前区間を台帳へ精算してから `ViewingRules` に渡す。前面切替なしで日次上限、日付変更、夜間開始・終了、一時解除期限を検知でき、判定後のブロック状態は次区間の加算可否に反映される。消灯時は区間を閉じて前面状態をクリアし、消灯中はタイマーで加算しない。JVM テストで時刻境界と日別台帳を確認した。判定結果は単一の Accessibility overlay に反映し、継続中は内容だけを更新、視聴可能への遷移またはサービス停止時に閉じる。D-pad のホームボタンと戻るキーでホームへ移動できる設計・実装だが、Android 上の操作と再入場は実機未確認。ブロック画面の一時解除入口は既存認証と期限保存へ接続した。

[根拠の記録](../../../raw/issues/2026-12-19_5/viewing-rules-verification.md)・[永続化の検証](../../../raw/issues/2026-12-20_7/progress-persistence.md)・[四択 UI の検証](../../../raw/issues/2026-12-20_7/override-choice-ui.md)・[時間境界の再判定](../../../raw/issues/2026-12-20_8/time-boundary-reevaluation.md)・[ブロック画面の接続](../../../raw/issues/2026-12-20_8/block-overlay-integration.md)・[一時解除のブロック画面接続](../../../raw/issues/2026-12-20_8/block-overlay-temporary-override.md)
