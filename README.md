# 校園分類大作戰 (Campus Supply Line)

Kotlin + Jetpack Compose 期末作業。致敬 Whitehouse Arcade 上的 **Supply Line**(分類/輸送帶玩法),
**只借用玩法**,主題、文字與音效皆為原創:校園裡的包裹與物品要送到正確的地點。圖示使用開源的 Material Symbols(見文末「素材與版權」)。

## 玩法

物品從輸送帶頂端落下,點畫面下方的地點,把**最靠近紅色底線**(有金色外框)的那一件送到正確的地方。

| 物品 | 地點 |
|---|---|
| 📖 📝 ✏️ 📚 | 圖書館 |
| 🍱 🍙 🍔 🍎 | 餐廳 |
| ⚽ 🎸 🏀 🎨 | 社團 |
| 🛏️ 👕 🧦 🧸 | 宿舍 |

- 分錯、或讓物品掉過底線 → 扣 1 條命(共 3 條),命用完遊戲結束。
- 每分對 10 件升一關;第 1 關 2 個地點,第 2 關 3 個,第 3 關起 4 個,速度與出現頻率逐關提高。
- 特殊物品:**金色物品**(星星徽章)分對得 3 倍分數;**炸彈**不屬於任何地點,點了就爆炸扣命,正確做法是不理它,讓它掉過底線(不扣命)。
- 關卡主題:第 3 關起,奇數關會抽一種主題(補給潮、炸彈警報、黃金時段、雙線快遞),偶數關是一般關讓玩家喘口氣。

## 基本功能(作業要求)

- 開始畫面、遊玩畫面、遊戲結束畫面(含「再玩一次」與「回主選單」)
- 暫停(按右上角的暫停鈕、返回鍵,離開 App 時也會自動暫停)
- 設定頁:音效、震動、畫面震動、答錯提示、難度、語言(繁體中文 / English),以及清除排行榜

## 自行實作的特色(至少三項)

1. **連擊倍率**:連續分對累積連擊,每 5 連擊倍率 +1,最高 ×5;分錯或漏接歸零。
2. **技能系統**:每分對 6 件輪流獲得「凍結」(輸送帶停 4 秒,可從容分類)或「清場」(清掉輸送帶上所有物品,每件 +5 分),每種最多存 3 次。
3. **本機排行榜**:前 5 名高分存在手機上(SharedPreferences),結束時顯示是否破紀錄;三種難度各有自己的排行榜。
4. **內建合成音效 + 觸覺回饋**:用 `ToneGenerator` 產生音效(沒有任何音檔,無版權疑慮),分錯時震動;都可以在設定頁個別關閉。
5. **分類回饋動畫**:答對時物品飛進箱子、箱子彈一下並飄出 `+分數`;答錯時物品被彈回、箱子抖動閃紅、畫面震動並飄出 `-1` 愛心,同時讓正確的箱子亮一下,告訴玩家本來該送去哪。引擎只記錄「分了什麼、送去哪、對不對」(`GameState.lastSort`),動畫全在 UI 層。
6. **特殊物品與關卡主題**:避免每一關都只是「更快一點」。金色物品是風險之外的獎勵(分數 ×3),炸彈則是「忍住不點」的反向操作,逼玩家看清楚再出手。第 3 關起奇數關會抽主題——**補給潮**(物品變密)、**炸彈警報**(炸彈頻繁)、**黃金時段**(金色物品很多)、**雙線快遞**(只出現兩個地點但更快),主題不會連續重複,輸送帶會染上主題色並顯示橫幅。規則全在 `GameEngine`(`LevelTheme`、`nextTheme`),畫面只負責繪製。
7. **設定頁與雙語介面**:設定頁可調整音效、震動、畫面震動、答錯提示與難度(簡單 / 普通 / 困難,影響輸送帶速度與出現頻率);語言可在繁體中文與 English 之間即時切換,不需要重新啟動。所有文字都放在 `strings.xml`(`values/` 為中文、`values-en/` 為英文),設定存在 SharedPreferences,第一次啟動時跟隨系統語言。

## 專案結構

```
app/src/main/java/com/example/campussupply/
├── MainActivity.kt        進入點,依畫面狀態切換 Screen,並套用語言設定
├── GameViewModel.kt       遊戲迴圈(~60 FPS)、畫面狀態、音效與排行榜串接
├── game/
│   ├── Models.kt          Category / ItemType / Difficulty / LevelTheme / BeltItem / GameState
│   └── GameEngine.kt      所有遊戲規則(純 Kotlin,不依賴 Android,可單元測試)
├── data/
│   ├── Analytics.kt       玩家行為事件的出口(預設只寫 Logcat,可接 Firebase,見 docs/ANALYTICS.md)
│   ├── ScoreRepository.kt 各難度前 5 名高分
│   ├── SettingsRepository.kt  GameSettings(音效、震動、難度、語言…)的存取
│   └── SoundPlayer.kt     ToneGenerator 音效
└── ui/
    ├── Theme.kt, StartScreen.kt, PlayScreen.kt, GameOverScreen.kt, SettingsScreen.kt
    ├── Localized.kt       讓整個畫面立即改用指定語言的資源
    ├── SortFx.kt          分類回饋動畫(飛進箱子、彈回、抖動、得分飄字)
    └── Icons.kt           物品 / 地點 / 技能 → 圖示資源的對應表
app/src/main/res/drawable/ic_*.xml   43 個向量圖示(Material Symbols)
app/src/main/res/values/strings.xml, values-en/strings.xml   所有介面文字(中文 / 英文)
app/src/test/.../GameEngineTest.kt   29 個規則單元測試
```

設計重點:**規則(GameEngine)與畫面(Compose)分離**。ViewModel 每個 frame 呼叫 `engine.update(dt)`,
把不可變的 `GameState` 快照推到 `StateFlow`,Compose 只負責依狀態繪製;輸送帶用 `Canvas` 畫,物品是帶陰影的圓角卡片,
上面疊向量圖示(`Icons.kt` 負責對應,所以 `game/` 套件完全不依賴 Android)。
物品圖示的顏色刻意不跟地點顏色綁定,避免玩家只靠顏色比對就能過關。

## 建置與執行

需要 Android Studio(Koala 以上)或 JDK 17+ 與 Android SDK 35。

```bash
./gradlew testDebugUnitTest   # 單元測試
./gradlew assembleDebug       # 產生 app/build/outputs/apk/debug/app-debug.apk
```

或直接用 Android Studio 開啟專案資料夾,按 Run。minSdk 24。

## CI / CD

使用 GitHub Actions(`.github/workflows/`):

- **CI**(`ci.yml`):push 到 `main` 與每個 Pull Request 都會跑單元測試 + `assembleDebug`(產出 debug APK 可從該次 run 的 Artifacts 下載),以及另一個 job 跑 Android lint。
- **Release**(`release.yml`):推送 `v*` 標籤即自動建置 APK 並建立 GitHub Release:
  ```bash
  git tag v1.0.1 && git push origin v1.0.1
  ```
  若 repo 設定了 `ANDROID_KEYSTORE_BASE64`、`ANDROID_KEYSTORE_PASSWORD`、`ANDROID_KEY_ALIAS`、`ANDROID_KEY_PASSWORD` 四個 Secrets,發佈的是簽章的 release APK;沒設定則退而發佈 debug APK。
  產生 keystore 並轉成 base64:`keytool -genkeypair -v -keystore release.jks -alias campus -keyalg RSA -keysize 2048 -validity 10000` 然後 `base64 -w0 release.jks`。**keystore 本身不要提交進 repo。**
- **Dependabot**(`dependabot.yml`):每週檢查 GitHub Actions 與 Gradle 依賴更新。

發版前記得先調整 `app/build.gradle.kts` 的 `versionCode` / `versionName`。

## 素材與版權

- 圖示:[Material Symbols](https://fonts.google.com/icons)(Google,Rounded、填滿樣式),授權 Apache License 2.0。
  已轉成 Android 向量圖放在 `app/src/main/res/drawable/ic_*.xml`;輸送帶、卡片、陰影與動畫以 Compose 繪製。
  Apache 2.0 授權全文:https://www.apache.org/licenses/LICENSE-2.0
- 音效:系統 `ToneGenerator` 即時合成,無音檔。
- 僅致敬原作的「分類」玩法;名稱、主題、文字皆為原創。

## AI 使用報告

見 [docs/AI_USAGE_REPORT.md](docs/AI_USAGE_REPORT.md)。
