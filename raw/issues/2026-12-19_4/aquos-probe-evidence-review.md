# Issue #4 AQUOS 再起動・退出ログの証跡再確認

2026-12-19 JST。[Issue #4](https://github.com/bundai223/tv-screentime/issues/4) と [PR #14](https://github.com/bundai223/tv-screentime/pull/14)。[再起動前後の観測](aquos-probe-reboot-observation.md)と [D-pad 再試験の観測](aquos-probe-final-observation.md)を補足し、再起動直後のイベントの参照元を訂正する。端末操作は行わなかった。

## 再起動後の自動復帰

- 現存する `/tmp/aquos-foreground.KoaImh/post-reboot.log` のプローブ行は 22:41:23.420 から始まる。`post-reboot-all-buffers.log` のプローブ行は 22:40:04.831 の Sharp の `lighticonservice`。いずれにも 22:39:57.269 の地上波行はない。
- 初回採取時の Codex セッション記録 `~/.codex/sessions/2026/12/19/rollout-2026-12-19T22-38-40-01a28e86-ad89-7cb1-92c9-97fd9e3020ce.jsonl` の33行目に、`adb logcat -d -v threadtime -s AquosProbe:I` の結果を `post-reboot.log` に保存し、直後に `head -30` で読むコマンドがある。77行目の終了コード0のツール出力から、該当のイベント行を再確認した。

```text
12-19 22:39:57.269  3800  3800 I AquosProbe: window package=jp.co.sharp.av.android.aquostvapp interactive=true eventUptimeMs=37455
12-19 22:39:57.271  3800  3800 I AquosProbe: window package=jp.co.sharp.av.android.tvcore interactive=true eventUptimeMs=37513
12-19 22:40:00.814  3800  3800 I AquosProbe: window package=jp.co.sharp.av.android.aquostvapp interactive=true eventUptimeMs=41488
```

- 37.455 秒は地上波ウィンドウイベントの uptime。`post-reboot-state` でサービスの有効化設定が残り、`post-reboot-accessibility` の `Bound services` でプローブのバインドを確認した。手動でのサービス再有効化やプローブ起動なしに自動復帰した。接続時刻と再起動後の最初のイベントは特定できない。
- 再アームした別試行は現存の `post-reboot.log` で照合した。YouTube のイベントを受けて 22:41:45.418 に表示し、22:41:49.987 に `overlay confirm`、22:42:00.432 に `overlay hidden reason=timeout` を記録した。表示から消去まで15.014秒。

## 再起動前の退出試行

同じ採取ディレクトリの `pre-reboot.log` で照合した。画面内の「ホームへ戻る」は `button` で消去し、`global home dispatched=true` とホームのウィンドウイベントに続いた。所有者もホームに戻ったことを目視した。

| 試行 | ログで確認した経過 |
| --- | --- |
| 物理ホーム | 22:36:47.522 ホームのウィンドウイベント → 22:36:47.556 `other-window` で消去 → 22:36:47.671 ホームのウィンドウイベント |
| 戻る | 22:37:13.450 `back` で消去 → 22:37:13.466 `global home dispatched=true` → 22:37:13.607 ホームのウィンドウイベント |
| 無操作 | 表示から15.020秒後の 22:37:37.132 に `timeout` で消去 → 次の記録は 22:38:47.432 の YouTube ウィンドウイベント |

この3試行は、消去直後の画面に関する所有者の記憶が曖昧で、確実な目視の裏付けはない。
