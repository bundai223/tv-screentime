# tv-screentime Wiki

[Wiki スキーマ](SCHEMA.md) に読み方と更新手順を記載しています。

## 既存資料

- [設計書](../docs/DESIGN.md)
- [初期設定と復旧](../tests/features/setup_and_recovery.feature)
- [使用時間の集計と表示](../tests/features/usage_tracking.feature)
- [視聴制限の一時解除](../tests/features/temporary_override.feature)
- [日次上限と夜間制限](../tests/features/viewing_limits.feature)

## ジャンル別索引

| ジャンル | 内容 | ページ数 |
| --- | --- | ---: |
| [user-experiences](pages/user-experiences/index.md) | リモコン操作や制限表示の使い勝手 | 0 |
| [architecture](pages/architecture/index.md) | 監視サービス、ルール判定、永続化の設計判断 | 2 |
| [security](pages/security/index.md) | パスコードや復旧コードの扱い、権限、プライバシー | 1 |
| [infrastructure](pages/infrastructure/index.md) | ビルド環境、依存関係、配布手順 | 1 |
| [templates](pages/templates/index.md) | Item、検証ログ、レビューで再利用する書式 | 0 |
| [reviews](pages/reviews/index.md) | レビューで確認した論点と判断理由 | 0 |
| [concepts](pages/concepts/index.md) | 日次上限、夜間帯、一時解除などの用語や考え方 | 0 |
| [entities](pages/entities/index.md) | 対象端末や関連コンポーネントの識別情報 | 0 |
| [device-validation](pages/device-validation/index.md) | AQUOS 実機の再現条件、観測結果、端末固有の制約 | 1 |
