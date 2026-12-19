---
title: Orca と pstack の開発手順
genre: infrastructure
summary: 既存設定でロールを解決し、PR の head SHA に検証と独立レビューの証跡をひも付ける。
updated: 2026-12-19
confidence: medium
status: active
sources:
  - raw/issues/2026-12-19_2/workflow-trial.md
  - raw/issues/2026-12-19_3/android-bootstrap.md
  - raw/issues/2026-12-19_3/pr-12-review.md
  - raw/issues/2026-12-19_3/pr-12-ci-sdk.md
---

[開発手順](../../../docs/DEVELOPMENT.md) に、Issue の仕様確認から監督者のマージ判断までを記載している。

- Issue #2 の試行では Codex のユーザー設定で実装・検証・レビューロールを解決できた。プロジェクト固有の設定は、解決や運用に不足が見つかったときに理由と適用範囲を決める。
- ロールの解決結果は候補として記録する。実行した担当とモデルは起動・実行時の証跡で確認する。Issue #2 ではロール別の実行は未確認で、レビュー候補は `same-model` だった。実装担当とは別のセッションに独立レビューを割り当てる。
- 検証・レビュー結果は対象の PR head SHA と一緒に記録する。head が更新されたら、マージ判断の前に新しい SHA で確認する。

- PR #11 では Codex CLI の feature/routine と trail reviewer を別セッションで起動し、最小タスクが終了コード 0 で完了した。Issue #3 の初回 Orca 起動 receipt には `gpt-6-luna` / `medium` が記録された。途中停止があり、前担当の実行モデルと完遂は確認できなかった。起動設定、実行時観測、完了結果は個別に記録する。

- PR #12 の Android CI では、SHA-256 形式に対応する checkout v6 を使い、PR イベントから head SHA を指定する。Actions の実行ログで checkout 後のコミット ID とビルド結果を確認する。
- Android SDK のセットアップでは、必要なパッケージを `packages` に明示する。PR #12 では setup-android v3 の既定パッケージ `tools` が SDK のリポジトリから取得できなかった。
