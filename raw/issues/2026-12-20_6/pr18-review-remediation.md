# PR #18 独立レビュー対応

- 日付: 2026-12-20
- 対象: GitHub Issue #6 / PR #18、レビュー対象 head `b243f50a9f6bd242b4616b223083eea6806d79c8da0de1bcef6466ce3118babf`
- 根拠: `/tmp/tvs-pr18-report.XMiO9K/review.md`、`docs/DESIGN.md` §5〜§8、`tests/features/setup_and_recovery.feature`

## 確認した事実と判断

- セットアップ完了判定は端末全体の Accessibility enabled フラグではなく、自アプリの `MonitorService` コンポーネントが有効サービス一覧に含まれる場合だけ true とする。監視サービスの登録・実動作は Issue #8 の範囲なので先取りしない。
- 対象選択から自アプリと地上波チューナーを除き、完了判定では選択済みパッケージのうち現在インストール済みの対象だけを数える。地上波は専用の夜間制限設定で扱い、日次上限対象に含めない。
- 日次上限、夜間帯、地上波設定、アプリ選択、全体オンオフは保存前に現在のパスコード認証を行う。認証ダイアログ、初回登録、復旧再設定、認証後の変更画面は数字パッドを提供し、一覧は ScrollView で下部の有効化操作まで到達できるようにする。
- 復旧保持テストは実際の `policy.targetApps` を含む保存キーを確認する。

## 検証

- OpenJDK 17 と `/tmp/tvs-issue3/sdk` で `:app:assembleDebug` と `:app:testDebugUnitTest` が成功。JVM テスト 23 件、失敗・スキップ 0。
- `git diff --check` 成功。
- ローカルの表示・フォーカス・Android パッケージ列挙、および実際の有効アクセシビリティサービス接続は Android TV 実機で未確認。AQUOS リモコンによる D-pad 操作・画面スクロール・数字パッド操作も未確認。監視サービス自体は後続 Issue #8。

## 関連ファイル

- `app/src/main/java/jp/bundai223/tvscreentime/MainActivity.kt`
- `app/src/main/java/jp/bundai223/tvscreentime/core/SetupState.kt`
- `app/src/test/java/jp/bundai223/tvscreentime/core/SetupStateTest.kt`
