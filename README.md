# 彩り歩き (IrodoriWalk)

> **あなたの歩みで世界に彩りを** — 世界は白黒のマップから始まる。
> あなたが歩いた道だけが、少しずつ彩られていく。

公式サイト(GitHub Pages): `https://<GitHubユーザー名>.github.io/IrodoriWalk/`
(ソースは [website/index.html](website/index.html)。ルートの index.html は転送用)

## 何をするアプリか

- 起動するとグレースケール(白黒)のマップが表示される
- 「記録を開始」すると GPS で歩いた軌跡を記録(この端末内の DB にのみ保存)
- 歩いた道が色付きの線で彩られる。**歩いた累積距離に応じて色相が進む**ので、
  歩けば歩くほど虹のように世界が彩られていく(2km で色相一周)
- テーマ切替:
  - **クラシック** — 白黒マップ + 鮮やかな彩色
  - **水彩パステル** — パステル調マップ + 半透明の水彩絵の具風ストローク

## 費用・アカウント登録

**一切不要。** 地図は [MapLibre](https://maplibre.org/)(オープンソース)+
[OpenFreeMap](https://openfreemap.org/)(OpenStreetMap ベースの無料タイル配信、
API キー不要・登録不要・利用制限なし)で表示する。
クレジットカード登録も API キーも必要ない。

## セットアップ

1. **Android Studio** でこのフォルダを開く → Gradle sync → 実機/エミュレータで Run。それだけ。
2. Gradle wrapper の jar はコミットしていないため、コマンドラインでビルドしたい場合は
   一度 `gradle wrapper` を実行するか、Android Studio に任せる
3. 単体テスト: `gradlew :app:testDebugUnitTest`(TrailBuilder の軌跡分割ロジック)

> **注意:** MapLibre のバージョン(`gradle/libs.versions.toml` の
> `maplibre = "11.5.2"` / `maplibreAnnotation = "3.0.0"`)はオフライン環境で
> 選定した既知の安定版。sync でエラーが出たら Maven Central の最新安定版に上げること。

## 構成

| パス | 役割 |
|------|------|
| `app/src/main/java/com/irodori/walk/MainActivity.kt` | 権限フロー → MapScreen |
| `ui/MapScreen.kt` | MapLibre 地図表示・軌跡の彩色描画・テーマ切替・記録 FAB |
| `ui/ThemeSetting.kt` | テーマ設定の永続化 (DataStore) |
| `ui/TrackViewModel.kt` | DB の点列 → 彩色セグメントへの変換を購読 |
| `track/LocationTrackingService.kt` | 位置記録のフォアグラウンドサービス |
| `track/TrailBuilder.kt` | 軌跡分割・累積距離計算(純粋ロジック、テスト有) |
| `track/TrackPoint.kt` ほか | Room エンティティ / DAO / DB |
| `res/raw/map_style_grayscale.json` | 白黒の MapLibre スタイル(OpenFreeMap タイル参照) |
| `res/raw/map_style_pastel.json` | パステルの MapLibre スタイル |

## 設計メモ

- マップスタイルは OpenMapTiles スキーマに対する**自作の最小スタイル JSON**
  (背景・水域・緑地・建物・道路・地名ラベルのみ)。白黒もパステルも
  レイヤーの色を変えるだけで完全に制御できる
- 位置記録は**アプリ使用中に開始するフォアグラウンドサービス**。
  `ACCESS_BACKGROUND_LOCATION` を要求しないので権限まわりがシンプルで、
  画面を消しても散歩中の記録は続く
- 「道に色がつく」は GPS 軌跡を LineManager で重ね描き(道路スナップなし = MVP)。
  精度 30m 超の測位点は捨て、150m/90秒 を超えるギャップで線を切る
- 位置取得には Google Play services の FusedLocationProvider を使用
  (これは端末の機能であり Maps API とは無関係・無料)
- 将来の拡張候補: 現在地の青丸表示(MapLibre LocationComponent)、
  バックグラウンド常時記録、彩った距離の統計・実績、軌跡の共有

詳細な計画と完了条件は [ISA.md](ISA.md) を参照。
