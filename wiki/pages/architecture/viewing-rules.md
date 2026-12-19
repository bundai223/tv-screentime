---
title: 視聴ルールと日次集計の境界
genre: architecture
summary: 午前0時の集計切替と夜間制限の終了を組み合わせて解除時刻を求める。
updated: 2026-12-19
confidence: medium
status: active
sources:
  - raw/issues/2026-12-19_5/viewing-rules-verification.md
---

# 視聴ルールと日次集計の境界

日次上限に達したアプリは午前0時に日次条件から外れる。午前0時が夜間帯に入る場合、事前に表示する解除時刻は夜間帯の終了とする。

集計の対象判定と台帳を独立させることで、対象から外したアプリがその日の合計に加えた時間を維持できる。警告済みの日付は呼び出し元で保管し、判定に渡す。

Java 17 の JVM テストでルールを検証済み。画面表示と実機試験は後続の統合時に確認する。

[根拠の記録](../../../raw/issues/2026-12-19_5/viewing-rules-verification.md)
