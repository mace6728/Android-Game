# 玩家行為分析

遊戲只透過 `data/Analytics.kt` 的 `Analytics` 介面送事件:

- 有 `app/google-services.json` 時用 `FirebaseAnalyticsAdapter`,事件送到 **Firebase Analytics**,
  同時記成 **Crashlytics** 的麵包屑(當機報告裡看得到當機前玩家做了什麼)。
- 沒有這個檔案時(CI、剛 clone 下來)用 `LogcatAnalytics`,只寫到 Logcat(`adb logcat -s Analytics`),**沒有任何資料離開手機**。

## 目前會送出的事件

| 事件 | 時機 | 主要參數 | 用來回答 |
|---|---|---|---|
| `game_start` | 開始一局 | difficulty | 有多少人開始玩、偏好哪個難度 |
| `level_up` | 升關 | level, theme, score, lives, play_seconds, difficulty | 關卡漏斗:每關的到達人數與花費時間 |
| `skill_used` | 使用凍結 / 清場 | skill, level, lives | 技能是在危急時用,還是閒置囤積 |
| `game_pause` | 暫停 | reason(user / background), level, play_seconds | 有多少人是被打斷、還是需要喘口氣 |
| `game_over` | 命用完 | score, level, theme, sorted, wrong, missed, max_combo, accuracy, play_seconds, pauses, freeze_used, clear_used, death_cause(wrong / missed / bomb), top_wrong_item, new_record, difficulty | 平均撐多久、怎麼死、哪個物品最容易搞錯 |
| `game_abandon` | 還在遊戲中就回主選單 | level, score, play_seconds, difficulty | 中途放棄的時間點 |
| `setting_changed` | 設定頁改選項 | setting, value | 哪些設定被改(例如很多人把難度調低) |
| `scores_cleared` | 清除排行榜 | — | — |

使用者屬性:`difficulty`、`language`,用來在報表裡分群。

> 每次分類(對 / 錯)**不**逐筆送出,而是在 `game_over` 彙總。一局可能點上百次,逐筆送會浪費流量與額度,
> 而且彙總後更好分析。

## 看數據時的幾個起點

- **難度是否合理**:`game_over` 的 `level` 分佈。如果多數人死在第 2、3 關,曲線太陡。
- **死因**:`death_cause` 若 `bomb` 偏高,炸彈的出現率或提示不夠明顯;`missed` 偏高則輸送帶太快。
- **最容易搞錯的物品**:`top_wrong_item` 集中在某幾個物品,代表圖示不好辨識或分類不直覺。
- **主題關卡**:比較 `level_up` 裡各 `theme` 的 `play_seconds` 差距,看哪種主題特別難。
- **技能**:`freeze_used` / `clear_used` 長期為 0,代表玩家不知道或不需要這個技能。

## Firebase 設定

程式碼已經接好(`data/CloudServices.kt`、`data/Analytics.kt`、`data/GlobalLeaderboard.kt`),只差專案設定檔:

1. 到 [Firebase Console](https://console.firebase.google.com) 建專案,新增 Android 應用程式,
   套件名稱要和 `app/build.gradle.kts` 的 `applicationId` 一致,下載 `google-services.json` 放到 `app/`(已在 `.gitignore`)。
2. 啟用 **Authentication → 匿名登入**(全球排行榜用)、**Firestore**,並部署專案根目錄的 `firestore.rules`。
3. 驗證:`adb shell setprop debug.firebase.analytics.app io.github.mace6728.campusrush`,
   然後在 Firebase Console 的 **DebugView** 即時看事件。正式報表約有一天延遲。
4. 在 Console 的 **自訂定義** 把想分析的參數(`level`、`death_cause`、`top_wrong_item`…)註冊成自訂維度 / 指標,
   報表才看得到。

GitHub Actions 的 release workflow 會從 `GOOGLE_SERVICES_JSON_BASE64` secret 還原這個檔案,見 [RELEASE.md](RELEASE.md)。

## 隱私

- 只送遊玩數據與匿名的 Firebase 應用程式實例 ID,不收集姓名、電子郵件、位置或裝置序號。
- 上架 Google Play 時,要在「資料安全性」表單誠實填寫(分析用途、資料是否加密傳輸),並在隱私權政策說明。
- 若面向歐盟玩家,需要事先取得同意,在同意前呼叫
  `FirebaseAnalytics.setAnalyticsCollectionEnabled(false)`。
- 要調整難度而不重新發版,可再加 Firebase **Remote Config**,把 `GameEngine` 裡的 `beltSpeed` / `spawnInterval` 係數改成遠端下發。
