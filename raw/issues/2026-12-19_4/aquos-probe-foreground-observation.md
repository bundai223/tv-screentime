# Issue #4 AQUOS のプローブ接続と前面切り替えの観測手順

2026-12-19 JST、AQUOS-TVJ19。先行の[事前確認](aquos-probe-device-preflight.md)で初回導入したプローブを所有者が 22:29 頃に有効化した。ADB 一覧で指定端末が `device`、端末プロパティが `AQUOS-TVJ19` であることを再確認した。端末の `AquosProbe` ログの取得時点では次の接続行があり、`window package=` 行はなかった。

```text
12-19 22:28:48.846 21261 21261 I AquosProbe: service connected interactive=true
```

通常の前面切り替えは、[実機試験手順](../../../docs/AQUOS-PROBE.md)に従って次のように確認する。

1. 操作前に対象端末のライブログを開始する。以下の `AQUOS_SERIAL` には所有者が指定した接続先を設定する。
   ```sh
   /private/tmp/tvs-issue3/sdk/platform-tools/adb -s "${AQUOS_SERIAL:?}" logcat -v threadtime -T 1 -s AquosProbe:I
   ```
2. リモコンでホーム → YouTube → ホーム → 地上波 → Android 設定 → ホームの順に表示し、各画面を目視できた時刻を秒単位で残す。
3. 各時刻に対して `window package=` の順序を照合し、実測の送信元とイベントが出なかった切り替えを記録する。照合対象の想定値は YouTube が `com.google.android.youtube.tv`、地上波が `jp.co.sharp.av.android.aquostvapp`。

取得済みログに対応する画面操作と目視の記録はないため、イベント欠落は判定できない。通常切り替え、全画面表示、スタンバイ・再起動、後片付けは未実施。
