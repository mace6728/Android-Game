# 玩家行為分析

遊戲只透過 `data/Analytics.kt` 的 `Analytics` 介面送事件,預設實作 `LogcatAnalytics` 只寫到 Logcat
(`adb logcat -s Analytics`),**沒有任何資料離開手機**。要看真實玩家的數據,再把實作換成 Firebase。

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

## 接上 Firebase

1. 到 [Firebase Console](https://console.firebase.google.com) 建專案,新增 Android 應用程式
   (套件名稱 `com.example.campussupply`),下載 `google-services.json` 放到 `app/`。
2. 專案層級 `build.gradle.kts` 的 plugins 加上:

   ```kotlin
   id("com.google.gms.google-services") version "4.4.2" apply false
   ```

3. `app/build.gradle.kts`:

   ```kotlin
   plugins {
       // ...原本的
       id("com.google.gms.google-services")
   }

   dependencies {
       implementation(platform("com.google.firebase:firebase-bom:33.5.1"))
       implementation("com.google.firebase:firebase-analytics")
       implementation("com.google.firebase:firebase-crashlytics") // 選用:收當機
   }
   ```

4. 新增 `data/FirebaseAnalyticsAdapter.kt`:

   ```kotlin
   package com.example.campussupply.data

   import android.content.Context
   import android.os.Bundle
   import com.google.firebase.analytics.FirebaseAnalytics

   class FirebaseAnalyticsAdapter(context: Context) : Analytics {
       private val firebase = FirebaseAnalytics.getInstance(context.applicationContext)

       override fun log(event: String, params: Map<String, Any>) {
           val bundle = Bundle()
           params.forEach { (key, value) ->
               when (value) {
                   is Int -> bundle.putLong(key, value.toLong())
                   is Long -> bundle.putLong(key, value)
                   is Float -> bundle.putDouble(key, value.toDouble())
                   is Double -> bundle.putDouble(key, value)
                   else -> bundle.putString(key, value.toString())
               }
           }
           firebase.logEvent(event, bundle)
       }

       override fun setUserProperty(name: String, value: String?) {
           firebase.setUserProperty(name, value)
       }
   }
   ```

5. 把 `createAnalytics` 改成 `= FirebaseAnalyticsAdapter(context)`。
6. 驗證:`adb shell setprop debug.firebase.analytics.app com.example.campussupply`,
   然後在 Firebase Console 的 **DebugView** 即時看事件。正式報表約有一天延遲。
7. 在 Console 的 **自訂定義** 把想分析的參數(`level`、`death_cause`、`top_wrong_item`…)註冊成自訂維度 / 指標,
   報表才看得到。

## 隱私

- 只送遊玩數據與匿名的 Firebase 應用程式實例 ID,不收集姓名、電子郵件、位置或裝置序號。
- 上架 Google Play 時,要在「資料安全性」表單誠實填寫(分析用途、資料是否加密傳輸),並在隱私權政策說明。
- 若面向歐盟玩家,需要事先取得同意,在同意前呼叫
  `FirebaseAnalytics.setAnalyticsCollectionEnabled(false)`。
- 要調整難度而不重新發版,可再加 Firebase **Remote Config**,把 `GameEngine` 裡的 `beltSpeed` / `spawnInterval` 係數改成遠端下發。
