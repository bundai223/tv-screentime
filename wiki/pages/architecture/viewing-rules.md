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
---

# 視聴ルールと日次集計の境界

日次上限に達したアプリは午前0時に日次条件から外れる。午前0時が夜間帯に入る場合、事前に表示する解除時刻は夜間帯の終了とする。

集計の対象判定と台帳を独立させることで、対象から外したアプリがその日の合計に加えた時間を維持できる。警告済みの日付は呼び出し元で保管し、判定に渡す。

Java 17 の JVM テストでルールを検証済み。画面表示と実機試験は後続の統合時に確認する。

日別使用量と一時解除期限は `KeyValueStore` に保存できる。再起動時は日別値を復元し、停止時間を集計しない。解除期限は絶対時刻を保持し、期限切れなら解除状態を復元しない。JVM テストは保存・復元、午前0時の新旧日別内訳、期限境界を確認する。Android SharedPreferences を介した実機再起動は未確認。

[根拠の記録](../../../raw/issues/2026-12-19_5/viewing-rules-verification.md)・[永続化の検証](../../../raw/issues/2026-12-20_7/progress-persistence.md)
