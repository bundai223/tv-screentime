# Orca と pstack で Issue を進める

1. **監督者が仕様と作業範囲を確認する。** GitHub Issue に目的、対象外、受け入れ条件、基点 SHA を残し、Orca で Issue 専用の worktree と実装担当を割り当てる。機能変更は [設計書](DESIGN.md) と [Gherkin](../tests/features/) の該当箇所を参照する。条件が曖昧なら、実装前に Issue で監督者の判断を得る。
2. **実装担当（`feature`）が変更して PR を作る。** worktree で pstack のロールを解決してから作業を開始する。差分を Issue の範囲に絞り、PR 本文に Issue リンク、変更内容、実行した確認と結果、未検証事項を記録する。監督者が Issue を閉じる運用では、PR は `Refs #番号` で関連付ける。
3. **検証担当（`routine`）が PR の head SHA を固定して確認する。** 変更に対応する受け入れ条件とコマンドを監督者から受け取り、検証した SHA、条件、コマンド、期待結果と実測、未検証事項を PR に記録する。端末での確認が必要な場合は機種と OS も残す。
4. **独立レビュー担当（`trail reviewer`）が同じ SHA をレビューする。** 監督者が実装者と別の担当・新規セッションに Issue、受け入れ条件、PR と検証証跡を渡す。レビュー担当は PR に対象 SHA、指摘、判定を残す。モデルが実装と一致する場合は `same-model` と記録する。修正は同じ PR で行い、更新後の head を検証・レビューし直す。
5. **監督者がマージとクローズを判断する。** 現在の head と検証・レビュー対象の一致を確認する。Issue に PR リンク、結果と残課題、再利用できる知見を記録した raw・Wiki のパスを残す。

## Codex で既存ロールを確認する

導入済みの `pstack-harness/SKILL.md` と `setup-pstack/` を含むスキルの親ディレクトリを `PSTACK_SKILLS_ROOT` に設定し、対象 worktree のルートで実行する。

```sh
resolver="${PSTACK_SKILLS_ROOT:?}/setup-pstack/scripts/check-models-config.py"
python3 "$resolver" --resolve --harness codex feature routine
```

レビュー時は実装の実行モデルと effort を確認し、`WORK_MODEL` を設定する。試行で候補を確認する場合は実装ロールの解決値を使い、候補と記録する。

```sh
python3 "$resolver" --resolve --harness codex --work-model "${WORK_MODEL:?}" 'trail reviewer'
```

PR にロール、解決結果と注意事項、実際に起動した担当・モデル・effort を確認できた範囲で記録する。取得できない項目は未確認とする。解決失敗や継承の指示が出た場合は `pstack-harness` のロール解決手順に従う。設定修正が必要なら、不足するロールと理由を Issue に記録し、このリポジトリ内の適用範囲を決める。

## Issue #2 の試行

この手順書を変更対象にする。Issue の3条件に対応する記述を確認し、上のロール解決、手順書から参照するファイルの存在確認、`git diff --check` を行う。その結果を添えて PR を開き、別担当が再現できるよう確認コマンドと対象 SHA を渡す。
