# Issue #4 AQUOS 実機の事前確認と APK 導入

2026-12-19 22:27 JST。所有者が指定した端末で、[実機試験手順](../../../docs/AQUOS-PROBE.md) に沿って実施した。

- ADB の接続状態は `device`。端末のプロパティは機種 `AQUOS-TVJ19`、Android `10`、API `29`、ABI 一覧 `armeabi-v7a,armeabi`。
- 導入前の `pm list packages -u jp.bundai223.tvscreentime.probe` は正常終了し、出力は空だった。
- `aab76d7` 時点の生成済み debug APK を導入し、ADB が `Success` を返した。導入後のパッケージ照会で `package:jp.bundai223.tvscreentime.probe` を確認した。APK の SHA-256 は `694a67a86a4dccfe33e54c78d8116bc4658c7abeac1345388e3cea2f1bb28d66`。
- 導入直後の `AquosProbe` ログ確認では接続行はなかった。次は所有者がリモコンで Android のアクセシビリティ設定を開き、「AQUOS 前面検知プローブ」を有効化する。サービス接続、目視を伴う試験、再起動、無効化・アンインストールは未実施。
