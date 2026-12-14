# B&Aアプリ 言語対応一覧

| 言語 | 設定コード | 文言ファイル | 選択・保存 | 確認状況 |
|---|---|---|---|---|
| 日本語 | `ja` | `language_jp.properties` | 実装済み。未設定・無効な設定値の既定言語 | 選択コードの単体テスト済み。設定画面の実機確認は未実施 |
| 英語 | `en` | `language_en.properties` | 選択・保存と画面更新を実装済み | 文言キー・書式指定子の単体テスト済み。実機確認は未実施 |

## 対象範囲

| 項目 | 日本語 | 英語 |
|---|---|---|
| ログイン・登録・アカウント | 文言あり | 文言あり |
| 地図・タイムライン・投稿詳細 | 文言あり | 文言あり |
| 投稿・検索ダイアログとカテゴリ名 | 文言あり | 文言あり |
| 設定・CSV・送受信結果 | 文言あり | 文言あり |
| Androidやライブラリが提供する表示 | 端末側の言語設定に従う箇所あり | アプリ内設定との連動は未対応 |

## 更新時の確認

- アプリの表示文言は `app/src/main/assets/` の言語ファイルで管理する。
- 言語を追加したら、キーの抜けと書式指定子（`%s`、`%d` など）の互換性を確認する。未翻訳キーは日本語を使用する。
- 投稿や検索条件のカテゴリ値はEnumと同じ内部値を使い、表示するときに翻訳する。
- 新しい言語を選択肢に出す前に、表示中の画面の再描画、再起動後の設定保持、主要画面の実機表示を確認する。

## 画面・項目別の表記

表の日本語は現行の文言ファイルに基づきます。英語は `language_en.properties` とデスクトップの言語対応一覧を参照してください。`%d` は整数、`%s` は文字列、`<br>` は表示上の改行です。

¹ Javaソース内に該当する文言キーの参照が見当たらない定義です。現在の画面に表示される項目とは区別します。

### アプリ名

| 画面・項目 | 日本語表記 | 設定・リソース |
|---|---|---|
| Androidのランチャー／アプリ名 | B&A App | `AndroidManifest.xml` の `@string/app_name`。言語ファイルにも `app.name` が定義されている |

### カテゴリ共通

地点登録・検索の選択肢、タイムライン・投稿詳細・地図ピンのカテゴリ表示で共通です。旧データの日本語名も同じ内部値に変換します。

| 日本語表記 | 文言キー | Enum | 保存・検索・通信の内部値 |
|---|---|---|---|
| 緊急 | `category.emergency` | `MainCategory.EMERGENCY` | `EMERGENCY` |
| 警告 | `category.warning` | `MainCategory.WARNING` | `WARNING` |
| 情報 | `category.info` | `MainCategory.INFO` | `INFO` |
| 支援 | `category.support` | `MainCategory.SUPPORT` | `SUPPORT` |
| 日常 | `category.daily` | `MainCategory.DAILY` | `DAILY` |

### 共通操作と下部ナビゲーション

共通ボタン・操作・通知

| 項目・表示場面 | 日本語表記 | 文言キー | 備考 |
|---|---|---|---|
| キャンセルボタン | キャンセル | `common.cancel` | |
| 登録ボタン | 登録 | `common.register` | |
| クリアボタン／リンク | クリア | `common.clear` | |
| 適用ボタン | 適用 | `common.apply` | |
| 検索条件の全体クリア | 全体クリア | `common.clear_all` | |
| 検索ボタン・説明 | 検索 | `common.search` | |
| 投稿ボタン・説明 | 投稿 | `common.post` | |
| メニューボタン・説明 | メニュー | `common.menu` | |
| 画面不明の通知 | 不明な画面です | `common.unknown_context` | |
| 操作不明の通知 | 不明な操作です | `common.unknown_option` | |

### ログイン

ログイン画面

| 項目・表示場面 | 日本語表記 | 文言キー | 備考 |
|---|---|---|---|
| アカウント入力欄のヒント | ユーザー名またはメールアドレス | `login.identifier_hint` | |
| パスワード欄のヒント | パスワード | `login.password_hint` | |
| ログインボタン | ログイン | `login.login` | |
| 新規登録へのリンク | 新規登録 | `login.register` | |
| 入力不足の通知 | ユーザー名またはメールアドレスとパスワードを入力してください | `login.input_required` | |
| 通信失敗の通知 | ネットワークエラーが発生しました | `login.network_error` | |
| ログイン失敗の通知 | ログインに失敗しました: %d | `login.failed` | |
| ログイン成功の通知 | ログインしました | `login.ok` | |

### 新規登録

新規登録画面

| 項目・表示場面 | 日本語表記 | 文言キー | 備考 |
|---|---|---|---|
| 地点登録の成功通知（末尾にカテゴリ名） | 登録しました： | `register.complete` | |
| 画面タイトル | 新規登録 | `register.title` | |
| ユーザー名欄のヒント | ユーザー名 | `register.username_hint` | |
| メールアドレス欄のヒント | メールアドレス | `register.email_hint` | |
| パスワード欄のヒント | パスワード | `register.password_hint` | |
| 登録ボタン | 登録 | `register.button` | |
| ログインへのリンク | ログインに戻る | `register.back_to_login` | |
| 入力不足 | すべての項目を入力してください | `register.fill_all` | |
| 通信失敗 | ネットワークエラーが発生しました: %s | `register.network_error` | |
| HTTPエラー | 登録に失敗しました: HTTP %d<br>%s | `register.http_error` | |
| 応答不正 | 登録は完了しましたが、応答データが不正です<br>%s | `register.invalid_response` | |
| 応答の解析失敗 | 応答の解析に失敗しました: %s<br>%s | `register.parse_error` | |
| 登録処理のエラー | 登録処理でエラーが発生しました: %s | `register.error` | |

### 地図・下部タブ・投稿詳細

地図・一覧・詳細

| 項目・表示場面 | 日本語表記 | 文言キー | 備考 |
|---|---|---|---|
| 地図メニューの地点登録 | 地点登録 | `menu.register_location` | |
| 地図メニューのCSV項目（旧） | CSVインポート | `menu.csv_import` | 定義のみ¹ |
| 地図メニューの送信同期 | 手動同期 | `menu.option3` | |
| 地図メニューの検索条件 | 検索条件 | `menu.search_condition` | |
| 地図タブ | 地図 | `bottom.map` | |
| タイムラインタブ | タイムライン | `bottom.timeline` | |
| 設定タブ | 設定 | `bottom.settings` | |
| 前回位置の使用通知 | 前回の位置情報を使用しています | `main.use_last_location` | |
| 現在地マーカー | 現在地 | `main.current_location` | |
| 現在地の取得成功 | 現在地を取得しました | `main.get_current_location` | |
| 現在地の取得失敗 | 現在地を取得できません | `main.error_get_current_location` | |
| 現在地への移動通知 | 現在地に移動しました | `main.center_on_current_location` | |
| 位置情報の許可通知 | 位置情報の許可がされました | `main.permitted_gps` | |
| 位置情報の拒否通知 | 位置情報の許可が拒否されました | `main.denied_gps` | |
| 設定未実装の旧通知 | 設定処理は未実装 | `main.settings_unimplemented` | 定義のみ¹ |
| 投稿詳細から地図へ移動するリンク | 地図で確認する | `detail.open_map` | |
| 地図ピンから投稿詳細を開く操作 | この投稿の詳細 | `detail.open_post_detail` | |
| カテゴリとサブカテゴリの説明 | カテゴリ / サブカテゴリ | `detail.category_sub_category` | 定義のみ¹ |
| 座標と時刻の説明 | 緯度, 経度 / 時刻 | `detail.location_timestamp` | 定義のみ¹ |
| メモの見出し | メモ | `detail.memo` | 定義のみ¹ |

### 地点登録

地点登録ダイアログ

| 項目・表示場面 | 日本語表記 | 文言キー | 備考 |
|---|---|---|---|
| ダイアログタイトル | 地点登録 | `dialog.register_location.title` | |
| カテゴリ欄 | カテゴリ | `dialog.register_location.category` | |
| サブカテゴリ欄 | サブカテゴリ（自由記述） | `dialog.register_location.sub_category` | |
| サブカテゴリ欄のヒント | 例：倒木、不審者など | `dialog.register_location.sub_category_hint` | |
| 緯度欄のヒント | 緯度 | `dialog.register_location.latitude_hint` | |
| 経度欄のヒント | 経度 | `dialog.register_location.longitude_hint` | |
| 時刻欄のヒント | 時刻 | `dialog.register_location.timestamp_hint` | |
| メモ欄のヒント | メモを入力 | `dialog.register_location.memo_hint` | |
| 写真追加ボタン | 写真を追加 | `dialog.register_location.add_photo` | |

### 検索条件

地図・タイムライン共通の検索ダイアログ

| 項目・表示場面 | 日本語表記 | 文言キー | 備考 |
|---|---|---|---|
| ダイアログタイトル | 検索条件 | `dialog.search_condition.title` | |
| カテゴリ複数選択 | カテゴリ | `dialog.search_condition.category` | |
| 件数プルダウン | 件数 | `dialog.search_condition.result_limit` | |
| サブカテゴリ欄 | サブカテゴリ | `dialog.search_condition.sub_category` | |
| サブカテゴリのヒント | サブカテゴリ | `dialog.search_condition.sub_category_hint` | |
| 開始日時欄 | 開始日時 | `dialog.search_condition.from` | |
| 終了日時欄 | 終了日時 | `dialog.search_condition.to` | |
| 空の日時の表示 | 未指定 | `dialog.search_condition.unspecified` | |
| メモキーワード欄 | メモキーワード | `dialog.search_condition.memo_keyword` | |
| キーワード欄のヒント | キーワード | `dialog.search_condition.keyword_hint` | |
| 半径欄（地図に適用） | 半径（m） | `dialog.search_condition.radius` | |
| 写真ありのチェックボックス | 写真ありのみ | `dialog.search_condition.has_photo` | |
| 未送信のチェックボックス | 未送信のみ | `dialog.search_condition.unsent_only` | |
| 負の半径のエラー | 半径は0以上で入力してください | `dialog.search_condition.radius_positive` | |
| 半径の数値入力エラー | 半径は数値で入力してください | `dialog.search_condition.radius_number` | |

### 写真・投稿処理のエラー

地点登録・写真・投稿詳細

| 項目・表示場面 | 日本語表記 | 文言キー | 備考 |
|---|---|---|---|
| 写真追加ダイアログのタイトル | 写真を追加 | `photo.add_picture` | |
| カメラで撮影する選択肢 | 写真を撮影 | `photo.take_photo` | |
| 画像を選ぶ選択肢 | 画像を選択 | `photo.select_picture` | |
| 投稿画像の読み上げ用説明 | 投稿画像 | `photo.image_description` | |
| 地点登録の座標入力エラー | 有効な位置情報を入力してください | `error.invalid_location` | |
| 地点登録失敗の通知 | 登録に失敗しました | `error.fail_register` | |
| 画像読込失敗 | 画像の読み込みに失敗しました | `error.read_picture` | |
| 画像処理失敗 | 画像の処理中にエラーが発生しました | `error.process_picture` | |
| カメラ起動失敗 | カメラ起動に失敗しました | `error.launch_camera` | |
| データ取得失敗 | 取得できませんでした | `error.fail_get` | |

### 設定・データ管理

設定トップと各設定画面

| 項目・表示場面 | 日本語表記 | 文言キー | 備考 |
|---|---|---|---|
| 設定画面タイトル | 設定 | `settings.title` | |
| 全般設定の項目・見出し | 全般設定 | `settings.general` | |
| アカウント設定の項目・見出し | アカウント設定 | `settings.account` | |
| データ管理の項目・見出し | データ管理 | `settings.data_management` | |
| CSV入出力の取り込みボタン | CSVインポート | `settings.csv_import` | |
| データ管理のCSV入出力リンク | CSV入出力 | `settings.csv_io` | |
| 設定トップに戻る操作 | 設定に戻る | `settings.back` | |
| 全般設定の言語欄 | 言語設定 | `settings.language` | |
| 言語プルダウンの日本語 | 日本語 | `settings.language_japanese` | |
| 言語プルダウンの英語 | English | `settings.language_english` | 言語選択肢は各言語の自称で表示 |
| 旧サーバー通信設定のラベル | サーバー通信設定 | `settings.server_connection` | 定義のみ¹ |
| データ管理のサーバー通信リンク | サーバー通信 | `settings.server_communication` | |
| 旧通信モード欄 | 通信設定 | `settings.communication_mode` | 定義のみ¹ |
| 旧通信モードの手動 | 手動 | `settings.communication_manual` | 定義のみ¹ |
| 旧通信モードの自動 | 自動 | `settings.communication_auto` | 定義のみ¹ |
| 旧同期ボタン | 同期実行 | `settings.sync_execute` | 定義のみ¹ |
| 旧自動同期の切替 | 自動同期を行う | `settings.auto_sync_enabled` | 定義のみ¹ |
| サーバー通信の同期間隔欄 | 自動同期 | `settings.auto_sync_interval` | |
| 同期間隔の無効選択肢 | 同期しない | `settings.auto_sync_none` | |
| 同期間隔の分数選択肢 | %d分 | `settings.auto_sync_minutes` | |
| 同期間隔の適用通知 | 同期間隔を%d分に設定しました | `settings.sync_settings_complete` | |
| 自動同期無効の適用通知 | 自動同期をしない設定に変更しました | `settings.sync_disabled_complete` | |
| サーバー通信の手動送信ボタン | 今すぐ手動同期 | `settings.manual_sync_now` | |
| CSV入出力の書き出しボタン | CSVエクスポート | `settings.csv_export` | |
| 全般設定のキャッシュ削除項目 | 地図タイルキャッシュ削除 | `settings.map_tile_cache_clear` | |
| 全般設定のアプリ情報リンク・タイトル | アプリ情報 | `settings.app_info` | |
| アカウント設定のユーザー情報欄 | ユーザー情報 | `settings.user_info` | |
| ユーザー情報の編集リンク | 編集 | `settings.edit` | |
| ログアウトリンク・確認ボタン | ログアウト | `settings.logout` | |
| 汎用確認ダイアログのタイトル | 確認 | `settings.confirm` | 定義のみ¹ |
| 確認・情報ダイアログのOKボタン | OK | `settings.ok` | |
| キャッシュ削除確認文 | 地図タイルキャッシュを削除しますか？ | `settings.confirm_clear_tile_cache` | |
| ログアウト確認文 | ログアウトしますか？ | `settings.confirm_logout` | |
| CSV入出力ダイアログタイトル | CSV入出力 | `settings.csv_io_title` | |
| サーバー通信ダイアログタイトル | サーバー通信 | `settings.server_communication_title` | |
| ユーザー情報の公開ID見出し | 公開ID | `settings.user_public_id` | |
| ユーザー情報のトークン見出し | トークン | `settings.user_token` | |
| 設定値・情報がないとき | 未設定 | `settings.not_set` | |
| アプリ情報のバージョン見出し | バージョン | `settings.app_version` | |
| アプリ情報のパッケージ見出し | パッケージ | `settings.app_package` | |
| 編集・CSV出力・キャッシュ削除の未実装通知 | 未実装です | `settings.placeholder` | |
| アカウント設定のパスワード変更リンク | パスワード変更 | `settings.change_password` | |
| CSVファイル選択 | CSV ファイルを選択 | `csv.select_file` | |
| CSV選択を開けない場合の通知 | インポートはアクティビティからのみ実行可能です | `csv.warn_import` | |
| CSV選択後の取り込み完了通知 | CSVインポートが完了しました | `csv.complete_import` | |

### パスワード変更

アカウント設定 → パスワード変更

| 項目・表示場面 | 日本語表記 | 文言キー | 備考 |
|---|---|---|---|
| ダイアログタイトル | パスワード変更 | `password_change.title` | |
| 現在のパスワード欄 | 現在のパスワード | `password_change.current_hint` | |
| 新しいパスワード欄 | 新しいパスワード | `password_change.new_hint` | |
| 確認用パスワード欄 | 新しいパスワード（確認） | `password_change.confirm_hint` | |
| 変更ボタン | 変更 | `password_change.execute` | |
| 入力不足 | すべての項目を入力してください | `password_change.input_required` | |
| 確認用と不一致 | 新しいパスワードが一致しません | `password_change.mismatch` | |
| 旧パスワードと同一 | 現在のパスワードと新しいパスワードが同じです | `password_change.same_password` | |
| 文字数不足 | 新しいパスワードは8文字以上で入力してください | `password_change.too_short` | |
| ログイン情報の欠落 | ログイン情報が見つかりません。再ログインしてください | `password_change.no_token` | |
| 成功通知 | パスワードを変更しました | `password_change.complete` | |
| 通信エラー | ネットワークエラーが発生しました: %s | `password_change.network_error` | |
| HTTPエラー | パスワード変更に失敗しました: %d | `password_change.failed` | |
| 応答不正 | パスワード変更は完了しましたが、応答データが不正です | `password_change.invalid_response` | |
| 応答の解析失敗 | 応答の解析に失敗しました: %s | `password_change.parse_error` | |
| 変更処理のエラー | パスワード変更処理でエラーが発生しました: %s | `password_change.error` | |

### 同期の送信・受信

地図の手動同期／設定 → データ管理 → サーバー通信

| 項目・表示場面 | 日本語表記 | 文言キー | 備考 |
|---|---|---|---|
| 同期中の重複操作 | 同期中です | `sync.already_syncing` | |
| ログイン情報の欠落 | ログイン情報が見つかりません。再ログインしてください | `sync.no_login` | |
| 送信対象なし | 送信対象のデータはありません | `sync.no_target` | |
| 送信結果 | サーバー送信が完了しました: 地点%d件 / 写真%d件 / 写真失敗%d件 | `sync.complete` | |
| 送信失敗 | サーバー送信に失敗しました: %s | `sync.failed` | |
| 通信エラー | ネットワークエラーが発生しました: %s | `sync.network_error` | |
| 投稿番号の応答不正 | 投稿番号の同期結果を確認できません。サーバーを更新してから再実行してください。 | `sync.uuid_response_invalid` | |
| 通常受信ボタン | 投稿を受信（最新100件・期間指定） | `receive.recent` | |
| 全件復元ボタン・確認タイトル | 投稿と写真を全件復元 | `receive.restore_all` | |
| 全件復元の確認文 | ログイン中のアカウントの投稿と写真をすべて受信します。通信量が増えるため、Wi-Fiでの実行をおすすめします。 | `receive.restore_confirm` | |
| 受信完了結果 | 受信完了：投稿%d件、写真%d件、写真取得失敗%d件、保留%d件 | `receive.complete` | |
| 受信中断結果 | 受信を中断しました：保存済み投稿%d件、写真%d件、写真取得失敗%d件、保留%d件。再実行できます。 | `receive.interrupted` | |
| 旧投稿の照合競合 | 旧投稿との対応を一意に確認できないため、同期を中止しました。データは保持されています。ログを確認してください。 | `sync.uuid_association_conflict` | |

## コードで組み立てる項目・内部値

| 画面・項目 | 表記・動作 | コード・内部値 |
|---|---|---|
| 全般設定 → 言語設定 | 日本語／English。未設定・無効な値は日本語 | `AppLanguage.JAPANESE`（`ja`）、`AppLanguage.ENGLISH`（`en`）、`baa_prefs` の `app_language` |
| 地点登録・検索 → カテゴリ | 翻訳済みラベルを表示。検索は複数選択可能 | 投稿の `category`、検索の `SearchCondition.getCategories()`。保存時はEnumと同じ値を使用 |
| タイムライン・投稿詳細 → カテゴリ行 | `情報 / 道路` のように表示 | カテゴリ表示名 + ` / ` + `subCategory`（自由記述） |
| タイムライン・投稿詳細 → 座標と日時 | `35.000000, 139.000000 / 2026-12-14 09:00:00` | `%.6f, %.6f / %s`、`latitude`、`longitude`、`timestamp` |
| タイムライン・投稿詳細 → メモ | 投稿者の入力を表示。未入力は空欄 | `memo` |
| 検索 → 件数 | `1 / 5 / 10 / 50 / 100 / 200 / 500 / 1000`。既定は50件 | `SEARCH_RESULT_LIMIT_OPTIONS`、`SearchCondition.DEFAULT_RESULT_LIMIT`、`resultLimit` |
| 検索 → 開始・終了日時 | `yyyy/MM/dd HH:mm:ss`。未指定は「未指定」 | `fromTimestamp`、`toTimestamp`。検索判定はハイフン区切りも受け付ける |
| 検索 → 半径・写真・未送信 | 半径はメートル。写真ありのみはオンで絞る。未送信のみはオンで未送信に絞る | `radiusMeters`、`hasPhoto = true`、`uploadFlg = false` |
| アカウント設定 → ユーザー情報 | `公開ID: <値>`、`トークン: <状態>` | `public_id`、`token`。トークンなしは「未設定」、ありは「ログインしました」 |
| アプリ情報 | `バージョン: <値>`、`パッケージ: <値>` | `versionName`、アプリのパッケージ名 |
| サーバー通信 → 自動同期の間隔 | 同期しない／1分／5分／10分／20分／30分／40分／50分／60分。既定は5分 | `auto_sync_interval_minutes`。`0` は同期しない |
| サーバー通信 → 受信範囲 | 通常は最新100件。期間指定がある場合は指定範囲。全件復元は全期間 | `from`、`to`、`restoreAll` |
| Android提供の日時選択・権限・ファイル選択 | OS・ライブラリ側の表記 | アプリ独自の言語ファイルの対象外。アプリが設定するタイトルは上の表を参照 |
