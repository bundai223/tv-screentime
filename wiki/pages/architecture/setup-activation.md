---
title: 初回セットアップと制限の有効状態
genre: architecture
summary: セットアップの完了状態と明示的なオン操作から制限の有効状態を判定する。
updated: 2026-12-20
confidence: medium
status: active
sources:
  - raw/issues/2026-12-19_6/setup-activation.md
  - raw/issues/2026-12-20_6/setup-input-paths.md
  - raw/issues/2026-12-20_6/pr18-review-remediation.md
  - raw/issues/2026-12-20_8/home-usage-recovery.md
---

# 初回セットアップと制限の有効状態

認証情報、対象アプリ、上限と夜間帯、アクセシビリティの完了状態を画面に渡せる形で扱う。対象アプリは `CATEGORY_LAUNCHER` または `CATEGORY_LEANBACK_LAUNCHER` から列挙したインストール済みパッケージから選ぶ。自アプリと地上波チューナーは選択肢から除外し、完了判定も現在インストール済みの選択対象に限る。未完了の行は対応する入力または Android のアクセシビリティ設定へ移動する。監視準備の判定は自アプリの `MonitorService` コンポーネントに限定し、端末上の別サービス有効化では完了にしない。Issue #8 の `MonitorService` は前面検知と集計を担い、ホームは `ViewingProgressStore` から当日値を復元して上限・残り時間・制限の実効状態を表示する。監視サービスが無効なら停止状態とアクセシビリティ設定への復旧導線を表示する。上限または夜間帯を保存すると一覧の完了状態をすぐ更新する。すべて完了し、利用者が明示的にオンにすると制限が有効になる。初期設定完了後の設定変更と制限のオンオフは認証後に保存する。設定済みの要求状態と実効状態は別に扱い、監視サービスが無効なら実効状態を停止する。

Java 17 の JVM テストと debug ビルドで判定・接続を確認済み。Issue #8 のホーム使用量表示と監視停止時の復旧案内は JVM テストとビルドで確認した。AQUOS のリモコン操作、端末上のアプリ列挙、アクセシビリティ設定への実機接続、再インストールは未確認。

[初期判定の記録](../../../raw/issues/2026-12-19_6/setup-activation.md)、[入力経路と認証の検証](../../../raw/issues/2026-12-20_6/setup-input-paths.md)、[PR #18 レビュー対応](../../../raw/issues/2026-12-20_6/pr18-review-remediation.md)、[ホーム表示と復旧導線](../../../raw/issues/2026-12-20_8/home-usage-recovery.md)
