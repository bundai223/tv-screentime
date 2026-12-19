# Issue #6 復旧コード実装とローカル検証

- 日付: 2026-12-20
- 対象: tv-screentime / GitHub Issue #6
- 根拠: `docs/DESIGN.md` §5、`tests/features/setup_and_recovery.feature`

## 判断と実装

- 復旧コードは初回セットアップ時に一度だけ発行し、利用者が保存確認するまで中断後も同じコードを再表示できるようにした。確認後は表示用の値を消し、再発行できない。
- 復旧コードによるパスコード再設定は認証情報だけを更新する。誤ったコードまたは無効な新パスコードでは何も変更しない。設定・使用量は変更しない。

## 検証

- `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home` と `ANDROID_HOME=/tmp/tvs-issue3/sdk` で `./gradlew :app:assembleDebug :app:testDebugUnitTest`: 成功。
- JVM テストで再設定成功後の旧・新パスコード、既存設定・視聴時間の保持、および失敗時の不変更を確認。
- Android TV 実機での D-pad 操作と、アンインストール・再インストール後の初期化は未確認。再インストール確認は後工程。
