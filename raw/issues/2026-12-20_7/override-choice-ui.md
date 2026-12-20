# Issue #7: 認証後の一時解除四択

- 日付: 2026-12-20
- 対象: #7、PR #20、`MainActivity`、`ViewingProgressStore`
- 確認: #7 は15分・30分・1時間・その日は無制限を要求する。設計と `temporary_override.feature` は期限の意味を定義し、#8 はブロック画面と監視サービスへの接続を担当する。
- 判断: 既存の `authenticate` を再利用し、認証後に四択を表示する。選択時点のローカル日付から期限を計算し、復元した日別台帳を保ったまま絶対期限を保存する。
- 実装: 初期設定画面に一時解除の操作を追加した。選択肢は15分、30分、1時間、翌ローカル午前0時で終了する無制限。
- 検証: Homebrew OpenJDK 17.0.21.1 と `/tmp/tvs-issue3/sdk` で `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ANDROID_HOME=/tmp/tvs-issue3/sdk ./gradlew :app:assembleDebug :app:testDebugUnitTest` が成功。既存 JVM テストが四つの期限、日付跨ぎ、期限ちょうどの失効、再起動復元と日別値維持を確認する。
- 未確認: AQUOS 実機でのリモコン操作・再起動後の画面挙動。期限保存を監視サービスやブロック画面に適用して解除を即時反映する接続は #8 の対象であり、本変更では行っていない。
- 関連: [Issue #7](https://github.com/bundai223/tv-screentime/issues/7)、[Issue #8](https://github.com/bundai223/tv-screentime/issues/8)、[設計](../../../docs/DESIGN.md)、[Gherkin](../../../tests/features/temporary_override.feature)
- 変更対象: `app/src/main/java/jp/bundai223/tvscreentime/MainActivity.kt`
