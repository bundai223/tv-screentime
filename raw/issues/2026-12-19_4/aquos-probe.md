# Issue #4 AQUOS 前面イベント・全画面プローブ

- 2026-12-19、[Issue #4](https://github.com/bundai223/tv-screentime/issues/4)。基点は PR #12 マージ後の main `f80e7a8cef0895d4caa1b20851ac4faaff2f256cab`。
- 対象は設計に記載された AQUOS-TVJ19 / Android 10 / API 29 / armeabi-v7a。今回の実機から取得した機種・OS・ABI 情報はない。
- 既存の Android SDK の `platform-tools/adb devices -l` を2回実行し、ともに一覧は空だった。ネットワーク探索、サイドロード、端末設定変更、再起動は実施していない。

## ローカルで確認したこと

`./gradlew --no-daemon assembleDebug testDebugUnitTest :aquos-probe:lintDebug` は成功。既存 JVM テスト2件成功、失敗・エラー・スキップ各0件。lint はエラー0件で、バックアップ規則、アイコン指定、解像度別リソースの警告が各1件。SDK XML version 4 の互換性警告も出た。

プローブ APK の署名は `apksigner verify --min-sdk-version 29` で検証成功。APK に Leanback 起動 Activity と `BIND_ACCESSIBILITY_SERVICE` で保護されたサービスがあり、`typeWindowStateChanged` と `canRetrieveWindowContent=false` を確認した。インターネット権限とネイティブライブラリは含まれない。

## Issue の実機条件

| 条件 | 観測結果 |
| --- | --- |
| YouTube・地上波・Android 設定・ホーム間の前面変化、スタンバイ復帰 | 未確認。端末接続がなかったため画面、パッケージイベント、スタンバイ前後のログはいずれも未取得。 |
| 全画面表示、D-pad、ホーム・戻るで退出、再入場 | 未確認。APK の実機起動とオーバーレイ操作未実施。 |
| 再起動後のサービス復帰条件と検知の制約 | 未確認。サービス接続時点や復帰直後のイベントは未取得。イベントの欠落や誤検知も未測定。 |

[検証手順](../../../docs/AQUOS-PROBE.md) に、同定、承認後のサイドロード・設定・電源操作、ログと目視の突き合わせ、終了時の片付けを記録した。
