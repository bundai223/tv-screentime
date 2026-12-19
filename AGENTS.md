# tv-screentime の作業指示

## ドキュメント運用（LLM wiki 方式）

- 構造と更新基準は [wiki/SCHEMA.md](wiki/SCHEMA.md) を参照する。
- セッション開始時に `load-wiki-as-context` を実行する。作業の区切り、検証完了時、push 前に `update-wiki` を実行する。スキルが利用できない環境ではスキーマの手順を手動で行う。
- 再利用できる知見は `raw/` に先に記録し、その記録を根拠に `wiki/pages/` に反映する。設計と受け入れシナリオは [設計書](docs/DESIGN.md) と [Gherkin](tests/features/) を参照する。
- Orca Item をクローズする前に `update-wiki` を実施し、該当 Item に反映先の raw と Wiki のパスを記録する。反映対象がなければ、更新なしと判断した理由を該当 Item に記録する。
