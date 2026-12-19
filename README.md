# tv-screentime

Android TV 単体で動くスクリーンタイムアプリ。YouTube など対象アプリの使いすぎと夜間利用を制限し、専用パスコードで制限のオンオフを切り替える。

- 対象機種（開発・検証用）: SHARP AQUOS-TVJ19 / Android 10 (API 29) / 32bit (armeabi-v7a)
- サーバー不要、単体アプリで完結
- 設計: [docs/DESIGN.md](docs/DESIGN.md)

開発の進め方は [Orca と pstack の手順](docs/DEVELOPMENT.md) を参照。

## ステータス

設計と受け入れシナリオ（`tests/features/`）は確定済み。Android TV アプリの骨格、JVM テストと CI、AQUOS 実機プローブ（`aquos-probe/`）を追加済みで、実装は Issue #4〜#9 で進行中。
