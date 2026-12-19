---
title: 初回セットアップと制限の有効状態
genre: architecture
summary: セットアップの完了状態と明示的なオン操作から制限の有効状態を判定する。
updated: 2026-12-19
confidence: medium
status: active
sources:
  - raw/issues/2026-12-19_6/setup-activation.md
---

# 初回セットアップと制限の有効状態

認証情報、対象アプリ、上限と夜間帯、アクセシビリティの完了状態を画面に渡せる形で扱う。すべて完了し、利用者が明示的にオンにすると制限が有効になる。オン操作は保存し、アクセシビリティが無効になった間は有効状態をオフにする。

Java 17 の JVM テストで判定を確認済み。Android との接続と実機試験は後続作業。

[検証の記録](../../../raw/issues/2026-12-19_6/setup-activation.md)
