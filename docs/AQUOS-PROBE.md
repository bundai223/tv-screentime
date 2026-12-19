# AQUOS-TVJ19 の前面イベントと全画面表示を検証する

対象は [Issue #4](https://github.com/bundai223/tv-screentime/issues/4) の AQUOS-TVJ19（設計上は Android 10 / API 29 / armeabi-v7a）。プローブ APK は独立したパッケージ `jp.bundai223.tvscreentime.probe` としてビルドする。

1. JDK 17 と Android SDK を [開発手順](DEVELOPMENT.md) に沿って用意し、`./gradlew --no-daemon assembleDebug testDebugUnitTest :aquos-probe:lintDebug` を実行する。APK は `aquos-probe/build/outputs/apk/debug/aquos-probe-debug.apk` に出力される。
2. `adb devices -l` で既存接続を確認する。所有者が特定したシリアルと一覧の `device` 行が対応する場合だけ、以下の読み取りを行う。出力が AQUOS-TVJ19 と一致することを確認する。空欄、`offline`、`unauthorized`、機種不一致なら中断する。
   ```sh
   adb -s "${AQUOS_SERIAL:?}" shell getprop ro.product.model
   adb -s "${AQUOS_SERIAL:?}" shell getprop ro.build.version.release
   adb -s "${AQUOS_SERIAL:?}" shell getprop ro.build.version.sdk
   adb -s "${AQUOS_SERIAL:?}" shell getprop ro.product.cpu.abilist
   ```
3. インストール前に `adb -s "${AQUOS_SERIAL:?}" shell pm list packages -u jp.bundai223.tvscreentime.probe` を実行する。`package:jp.bundai223.tvscreentime.probe` が出た場合、または照会が失敗した場合はここで中止する。既存 APK の更新や削除は行わない。未導入を確認し、サイドロードとアクセシビリティ設定変更の明示承認を得てから実施する。
   ```sh
   adb -s "${AQUOS_SERIAL:?}" install aquos-probe/build/outputs/apk/debug/aquos-probe-debug.apk
   adb -s "${AQUOS_SERIAL:?}" logcat -v threadtime -T 1 -s AquosProbe:I
   ```
   リモコンで Android のアクセシビリティ設定から「AQUOS 前面検知プローブ」を有効化する。ログに `service connected` が出るか記録する。
4. 下表の順にリモコンで操作し、目視結果とログを対にして記録する。電源操作・再起動は明示承認後に行う。再起動で logcat が切れたら同じ端末を再同定し、同じ絞り込みで端末ログを読み直す（再起動直後のログ確認時は `-T 1` を外す）。
5. 操作を受け付けない、表示が残り続ける、または想定外の画面を覆う場合は試行を中断する。ホームで抜けられる場合は Android 設定からプローブのアクセシビリティサービスを無効にする。設定を開けない場合は、端末を再同定し、所有者の承認のもとで `adb -s "${AQUOS_SERIAL:?}" shell am force-stop jp.bundai223.tvscreentime.probe` を実行してからサービスを無効にする。通常表示とリモコン操作が戻ったことを確認し、異常直前の操作とログを記録する。その場では再アームせず、検証を終了する。
6. 検証終了後、承認に従ってアクセシビリティサービスを無効化し、プローブをアンインストールする。ログには操作時刻とパッケージ名が入るため、共有記録には対象操作の必要な行だけを転記し、シリアルは伏せる。

| 試験 | 操作と記録する観測 |
| --- | --- |
| 前面候補 | オーバーレイ試験を開始する前に、ホーム → YouTube → ホーム → 地上波 → Android 設定 → ホームの順に表示する。各切替の目視時刻と `window package=` の順序を照合する。YouTube は `com.google.android.youtube.tv`、地上波は `jp.co.sharp.av.android.aquostvapp` を想定し、実測パッケージと無イベントの遷移を記録する。 |
| スタンバイ復帰 | YouTube と地上波を表示した状態で、それぞれスタンバイと復帰を試す。画面状態、`screen action=`、`interactive=`、復帰直後とリモコン操作後の最初のウィンドウイベントを記録する。 |
| 全画面と D-pad | TV ホームからプローブを開き、「YouTube の全画面試験を開始（1回）」を決定してから、ホーム経由で YouTube を開く。`overlay shown` と画面の覆い方、上下のフォーカス移動、決定後の表示と `overlay confirm` を確認する。表示は試行につき1回、最大15秒。 |
| ホーム・戻ると再入場 | ホーム、戻る、「ホームへ戻る」の決定、無操作のタイムアウトを各1試行ずつ確認する。各試行はプローブを開いて明示的に再アームし、YouTube に入って表示を確認してから対象の操作を行う。戻るとボタンは Android のホーム操作を要求する。目視で遷移、ログで消去理由と消去直後に再表示しないことを記録する。ホームのイベントが欠けた場合はタイムアウトによる消去までの時間も記録する。次の試行で再アームして YouTube を開き、別パッケージのイベントが欠けていても再表示できるか確認する。 |
| 再起動後の復帰 | サービスを有効にした状態で承認済みの再起動を行い、プローブを開く前にサービス接続と最初のウィンドウイベントを探す。ログ欠落時は、プローブを起動せず YouTube・地上波へ切り替え、イベントが来るかを試す。手動の再有効化が必要だったか、どの操作から観測が戻ったかを記録する。 |

`TYPE_WINDOW_STATE_CHANGED` はウィンドウやペインの状態変化を示す。送信元パッケージを前面候補として扱い、通知やシステム UI の割り込み、イベント欠落、同一パッケージ内のイベントは目視と突き合わせる。ログは画面内容を取得しない。試験開始後の最初の有効な YouTube イベントでアームを消費する。開始前のイベントは無視し、表示の成否にかかわらず次の試行には明示的な再アームが必要。未消費のアームは5分経過、画面オフ、サービスの中断・終了で失効する。再起動試験ではサービス接続とイベント受信を観測する。

[AccessibilityEvent API](https://developer.android.com/reference/android/view/accessibility/AccessibilityEvent) · [AccessibilityService API](https://developer.android.com/reference/android/accessibilityservice/AccessibilityService)
