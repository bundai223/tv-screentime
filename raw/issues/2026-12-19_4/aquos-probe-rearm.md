# Issue #4 AQUOS プローブの再アームと復旧手順

- 2026-12-19、[PR #13](https://github.com/bundai223/tv-screentime/pull/13) の P2 対応。作業開始時のローカルと PR の head は `2f22fffba8aa1811a6b48e6fac95b2b1ca62b9eb1b9343e05b580bec567ab0a8` で、作業ツリーはクリーンだった。
- ホームのパッケージイベントが欠けると、YouTube の再入場と重複イベントは送信元だけでは区別できない。試行はプローブ画面から明示的にアームし、開始後の最初の有効な YouTube イベントで消費する方式に変更した。退出後は次の試行を開始すれば、ホームイベントを受信していなくても YouTube イベントで表示を試みる。
- [実機手順](../../../docs/AQUOS-PROBE.md) に、既存 APK が見つかった場合の中止、表示異常時のサービス停止と復旧確認、試行ごとの再アームを追記した。

## ローカル検証

`./gradlew --no-daemon --rerun-tasks assembleDebug testDebugUnitTest :aquos-probe:lintDebug` は成功。アプリとプローブの debug APK を生成。JVM テストはアプリ2件、プローブ3件が成功し、失敗・エラー・スキップは0件。プローブのテストでは、別パッケージを経由せず再アームした場合の再受理、消費直後の重複抑制、再アーム前に発生したイベントの除外、期限切れ・取り消しを確認した。

プローブ lint はエラー0件で、既存警告3件（`DataExtractionRules`、`MissingApplicationIcon`、`IconMissingDensityFolder`）。SDK XML 互換性の警告も発生した。`git diff --check` は成功。

実機への接続・操作は行っていない。AQUOS 上でのイベント配送、オーバーレイ表示・消去、リモコン操作、復旧手順の結果は未確認。
