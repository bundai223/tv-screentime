# PR #18 の入力停止と復旧コード初回発行

- 日付は 2026-12-20。対象は [Issue #6](https://github.com/bundai223/tv-screentime/issues/6) と [PR #18](https://github.com/bundai223/tv-screentime/pull/18)。比較基点は `eb24c638b470203f4061789381309b7395901099f3853407c4519fbb06320d3a`。
- 認証と復旧の入力欄は試行制限中に無効になっていたが、共有の数字パッドは入力欄を直接更新していた。数字パッドで編集する直前に入力欄の有効状態を確認する。既存のタイマーが欄を再び有効にすると数字パッドも編集できる。
- 保存済みパスコードと未発行の復旧コードがある状態で必須項目を開くと、保存済みパスコードで認証してから初回発行する。発行と表示は既存の操作と共通化し、画面が中断された場合は保存確認前のコードを再表示する。
- 検証対象は `MainActivity.kt` と `tests/features/setup_and_recovery.feature`。JDK 17 で `./gradlew :app:assembleDebug :app:testDebugUnitTest` が成功し、JVM テスト23件が通過した。`git diff --check` も成功した。
- Gherkin に認証と復旧での数字パッドの停止・再開、必須項目からの初回発行を追加した。D-pad 操作と画面遷移の実機確認は未実施。
