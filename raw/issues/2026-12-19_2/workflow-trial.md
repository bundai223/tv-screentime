# Issue #2 の開発手順試行

2026-12-19。対象は [Issue #2](https://github.com/bundai223/tv-screentime/issues/2)。作業開始時の `main` と Orca worktree の基点はともに `6a21724`（Wiki 初期化 PR #10）。

- Issue の3条件に対して、[開発手順](../../../docs/DEVELOPMENT.md) に担当と証跡、既存設定の解決コマンド、手順書を対象にした試行を記載した。
- worktree に `.agents/pstack-models.md` はなく、導入済みの resolver は Codex のユーザー設定から `feature` と `routine` の arm 1 を `gpt-6-luna@medium` に解決した。実装候補を `--work-model gpt-6-luna@medium` で渡すと、`trail reviewer` の arm 1 は `gpt-6-luna@high` となった。resolver は同系列の別モデルが許可されていないため `same-model` と報告した。
- 既存設定で3ロールとも解決できたため、プロジェクト固有設定の追加は見送った。独立レビューの担当は監督者が別セッションに割り当て、同じ PR の head で検証とレビューの証跡をそろえる。
- 手順書の resolver コマンド、README から手順書への参照、手順書から設計書と Gherkin ディレクトリへの参照、`git diff --check` をローカルで確認した。実装は Orca の Issue 専用 worktree に配信されたこの worker が担当した。
- ロール別の起動・実行モデル、別担当による検証と独立レビューは未確認。別担当の検証結果と判定は対象 head SHA とともに PR に追記する。
