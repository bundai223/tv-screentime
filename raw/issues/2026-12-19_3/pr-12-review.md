# PR #12 のレビュー修正

- 対象日 2026-12-19、[PR #12](https://github.com/bundai223/tv-screentime/pull/12)、[Issue #3](https://github.com/bundai223/tv-screentime/issues/3)。
- 旧 head `62888db` の [Android 実行 50488356682](https://github.com/bundai223/tv-screentime/actions/runs/50488356682) は `pull_request` イベント。checkout v4 は `refs/pull/12/merge` 用の64桁のコミット ID を fetch できず、APK の組み立てと JVM テストはスキップされた。調査時点で push イベントの実行記録はなく、workflow の push 対象は main のみ。
- リポジトリの形式は `git rev-parse --show-object-format` で `sha256` と確認した。checkout v4 は明示したコミット ID を40桁で識別し、v6 は64桁も識別してリモートのオブジェクト形式で初期化する。[v6 の入力処理](https://github.com/actions/checkout/blob/v6/src/input-helper.ts) · [v6 の初期化処理](https://github.com/actions/checkout/blob/v6/src/git-source-provider.ts)。
- PR イベントには head SHA を指定してレビュー対象をビルドする。push と手動実行はイベント既定の checkout を使う。workflow の権限は `contents: read`。
- 日次上限シナリオに `@device` を追加し、日中に2アプリの合計が60分に達した際のブロックと翌07:00の表示を実機で確認する項目として対応表に記載した。AQUOS での実機観測は今後の検証対象。
