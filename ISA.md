# ISA — 彩り歩き (IrodoriWalk)

> 「あなたの歩みで世界に彩りを」— 歩いた道に色がついていく Android アプリ。

## 1. Problem
白黒の世界(グレースケールのマップ)から始まり、自分が実際に歩いた道だけが
彩色されていく体験を提供する Android アプリがまだ存在しない(この環境に)。

## 2. Current state
- `C:\Users\user\IrodoriWalk` は存在しない。ゼロから作成。
- Google Maps Platform の API キーは未取得(ユーザー確認済み)。
- 環境: Windows 11。Android SDK / Java の有無はセッション中の Bash 不調により未確認。

## 3. Ideal state
- Android Studio で開いてビルドできる Kotlin + Jetpack Compose プロジェクト。
- 起動するとグレースケールのマップが表示され、記録開始で歩いた軌跡が
  色付きラインとして描かれ、アプリを閉じても記録が残る(Room 永続化)。
- 設定でテーマを切替できる:
  - **クラシック**: 白黒マップ + 鮮やかな彩色(歩行距離に応じて色相が進む)
  - **水彩パステル**: パステル調マップ + 半透明・太ストロークの水彩風彩色
- **API キー・課金アカウント・登録を一切必要としない**(2回目の要望で確定)。

## 4. Scope
- **In scope:** 前景記録(アプリ使用中に開始したフォアグラウンドサービス)、
  Room 永続化、2テーマ、軌跡の色相プログレッション、権限フロー、単体テスト(軌跡分割ロジック)
- **Out of scope:** バックグラウンド常時記録(ACCESS_BACKGROUND_LOCATION)、
  Roads API での道路スナップ、共有機能、iOS、実績/ゲーミフィケーション

## 5. Constraints
- Kotlin + Jetpack Compose。ユーザー選択。
- **費用・カード登録・API キーゼロ**: MapLibre + OpenFreeMap(ユーザー選択、2回目)。
- minSdk 26 / targetSdk 35。

## 6. Approach
- 地図は **MapLibre Android SDK**(AndroidView 統合)+ **OpenFreeMap** のベクタータイル
  (キー不要・無制限)。当初の Google Maps 実装から差し替え。
- ベースマップは OpenMapTiles スキーマへの**自作最小スタイル JSON** 2種
  (白黒 / パステル)。res/raw から読み込み `Style.Builder().fromJson()`。
- 「道に色がつく」は GPS 軌跡を **LineManager**(annotation plugin)で重ね描き。
- 色相は**歩行累積距離**に応じて進む(2km で色相一周)→「歩くほど世界が彩られる」演出。
- 水彩風は「太い低アルファ + 細い高アルファ」の二重ストロークで滲みを表現。
- 記録は位置タイプのフォアグラウンドサービス。バックグラウンド権限は不要のまま
  画面オフでも散歩中の記録が続く(フィットネスアプリの標準パターン)。
- 却下した代替案: Google Maps 続行(表示は¥0だがカード登録必須で要望に反する)、
  osmdroid(パステルテーマが実現困難)、Ramani-Maps ラッパー(API 安定性が未検証)、
  道路スナップ・タイルオーバーレイ塗り(MVP に過剰)。

## 7. Steps
1. ISA + プロジェクト骨格(Gradle 設定、バージョンカタログ)
2. マップスタイル JSON 2種 + リソース + マニフェスト
3. データ層(Room: TrackPoint / Dao / Database)+ 軌跡分割ロジック(TrailBuilder)+ 単体テスト
4. フォアグラウンド位置記録サービス
5. UI(MapScreen、テーマ切替、記録 FAB、権限フロー)
6. README(API キー取得手順込み)
7. ビルド検証(Bash 回復後 or ユーザーの Android Studio で)

## 8. Risks & reversibility
- 全て新規ファイル作成のみ → 完全に可逆(フォルダ削除で元通り)。
- ライブラリのバージョン組合せ不整合 → 既知の安定組合せ(AGP 8.7.x / Kotlin 2.0.21 /
  maps-compose 6.4)を採用。初回 sync で判明するので修正容易。
- このセッションでは Bash が不調でビルド未検証の可能性 → Verification に正直に記録。

## 9. Dependencies
- OpenFreeMap のタイル配信(無料・キー不要。落ちていたら地図が出ないが軌跡データは無事)。
- Android Studio(Gradle wrapper jar はコミットしないため、初回は AS の Gradle か
  `gradle wrapper` で補完)。
- MapLibre のバージョン(11.5.2 / annotation 3.0.0)はオフライン選定 → sync 時に要確認。

## 10. Ownership
- コード・設計・README: エージェント
- API キー取得・課金アカウント・実機テスト: ユーザー
- ビルド検証: エージェント(環境が許せば)、そうでなければユーザーの AS で

## 11. Done criteria
- [ ] プロジェクトが Android Studio で Gradle sync に成功する
- [ ] TrailBuilder の単体テストが通る
- [ ] **API キーなしで**グレースケールマップが表示される
- [ ] 記録開始→移動→軌跡が色付きで描画され、再起動後も残る
- [ ] 設定でパステル水彩テーマに切替でき、マップと軌跡の描画が変わる

## 12. Verification
- Gradle sync / `gradlew :app:testDebugUnitTest` / 実機 or エミュレータで手動確認。
- 結果はここに追記する。
- **2026-07-05:** コード作成完了。Bash 不調により本セッションではビルド未実行。
- **2026-07-05 (2):** ユーザー要望「お金を賭けずに」を受け Google Maps → MapLibre +
  OpenFreeMap に全面差し替え(API キー・課金登録が完全に不要になった)。
  変更範囲: 依存関係 / マニフェスト / スタイル JSON 2種(自作) / MapScreen。
  GPS 記録・Room・TrailBuilder・テーマ設定・テストは無変更。ビルドは引き続き未実行。
