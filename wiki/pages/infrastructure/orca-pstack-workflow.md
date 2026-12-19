---
title: Orca と pstack の開発手順
genre: infrastructure
summary: 既存設定でロールを解決し、PR の head SHA に検証と独立レビューの証跡をひも付ける。
updated: 2026-12-19
confidence: medium
status: active
sources:
  - raw/issues/2026-12-19_2/workflow-trial.md
---

[開発手順](../../../docs/DEVELOPMENT.md) に、Issue の仕様確認から監督者のマージ判断までを記載している。

- Issue #2 の試行では Codex のユーザー設定で実装・検証・レビューロールを解決できた。プロジェクト固有の設定は、解決や運用に不足が見つかったときに理由と適用範囲を決める。
- ロールの解決結果は候補として記録する。実行した担当とモデルは起動・実行時の証跡で確認する。Issue #2 ではロール別の実行は未確認で、レビュー候補は `same-model` だった。実装担当とは別のセッションに独立レビューを割り当てる。
- 検証・レビュー結果は対象の PR head SHA と一緒に記録する。head が更新されたら、マージ判断の前に新しい SHA で確認する。
