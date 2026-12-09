# 校園分類大作戰 (Campus Supply Line)

Kotlin + Jetpack Compose 期末作業。致敬 Whitehouse Arcade 上的 **Supply Line**(分類/輸送帶玩法),
**只借用玩法**,主題、文字與音效皆為原創:校園裡的包裹與物品要送到正確的地點。圖示使用開源的 Material Symbols(見文末「素材與版權」)。

## 玩法

物品從輸送帶頂端落下,點畫面下方的地點,把**最靠近紅色底線**(有金色外框)的那一件送到正確的地方。

| 物品 | 地點 |
|---|---|
| 書本、筆記、鉛筆、課本 | 圖書館 |
| 麵、飯、漢堡、蘋果 | 餐廳 |
| 足球、音樂、籃球、調色盤 | 社團 |
| 床、衣服、洗衣、玩具 | 宿舍 |

- 分錯、或讓物品掉過底線 → 扣 1 條命(共 3 條),命用完遊戲結束。
- 每分對 10 件升一關;第 1 關 2 個地點,第 2 關 3 個,第 3 關起 4 個,速度與出現頻率逐關提高。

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
6. **設定頁與雙語介面**:設定頁可調整音效、震動、畫面震動、答錯提示與難度(簡單 / 普通 / 困難,影響輸送帶速度與出現頻率);語言可在繁體中文與 English 之間即時切換,不需要重新啟動。所有文字都放在 `strings.xml`(`values/` 為中文、`values-en/` 為英文),設定存在 SharedPreferences,第一次啟動時跟隨系統語言。
7. **無障礙(TalkBack)**:所有可點的元件都有角色與說明(按鈕、開關、單選);輸送帶對 TalkBack 是單一節點,只朗讀「最前面的物品是什麼」並在換成下一件時自動再唸一次,
   分數、最高分與剩餘命數各合成一句話;分類箱會說明「把最前面的物品送到這裡」;可點的目標至少 48dp,按鈕高度能隨系統字體放大。
   尚未處理:地點箱子上的白字對橘色底的對比度偏低(約 2:1),以及沒有色盲專用模式。

## 專案結構

```
app/src/main/java/com/example/campussupply/
├── MainActivity.kt        進入點,依畫面狀態切換 Screen,並套用語言設定
├── GameViewModel.kt       畫面狀態與遊戲進度(`tick(dt)` 推進);儲存與音效由建構子注入(正式組裝見 factory)
├── game/
│   ├── Models.kt          Category / ItemType / Difficulty / BeltItem / GameState
│   └── GameEngine.kt      所有遊戲規則(純 Kotlin,不依賴 Android,可單元測試)
├── data/
│   ├── Stores.kt          ScoreStore / SettingsStore / SoundEffects 介面(ViewModel 只依賴這些)
│   ├── ScoreRepository.kt 各難度前 5 名高分
│   ├── SettingsRepository.kt  GameSettings(音效、震動、難度、語言…)的存取
│   └── SoundPlayer.kt     ToneGenerator 音效
└── ui/
    ├── Theme.kt           色彩與共用尺寸(Dimens)
    ├── StartScreen.kt, GameOverScreen.kt, SettingsScreen.kt
    ├── GameLoop.kt        用 Compose frame clock(withFrameNanos)驅動遊戲,暫停 / 背景時完全停止
    ├── Localized.kt       讓整個畫面立即改用指定語言的資源
    ├── Icons.kt           物品 / 地點 / 技能 → 圖示與文字資源的對應表
    └── play/              遊玩畫面,依區塊拆開
        ├── PlayScreen.kt  把各區塊排在一起,協調分類回饋(位置、飛行、畫面震動)
        ├── Hud.kt, Belt.kt, SkillBar.kt, BinRow.kt, PauseOverlay.kt
        └── SortFx.kt      分類回饋動畫(飛進箱子、彈回、抖動、得分飄字)
app/src/main/res/drawable/ic_*.xml   40 個向量圖示(Material Symbols)
app/src/main/res/values/strings.xml, values-en/strings.xml   所有介面文字(中文 / 英文)
app/proguard-rules.pro               release 版的 R8 規則(目前不需要額外規則)
gradle/libs.versions.toml            依賴與外掛版本集中在這裡(version catalog)
app/src/test/                        52 個單元測試:GameEngineTest(規則)、GameViewModelTest(tick、排行榜、設定)、
                                     ScoreRepositoryTest / SettingsRepositoryTest、StringResourcesTest(中英文字串對應);
                                     Fakes.kt 是假的儲存與音效
.github/workflows/ci.yml             每次 push / PR 自動跑單元測試、lint、debug 與 release 組建
```

設計重點:**規則(GameEngine)與畫面(Compose)分離**。ViewModel 每個畫面更新(`GameLoop`)呼叫 `engine.update(dt)`,
把不可變的 `GameState` 快照推到 `StateFlow`,Compose 只負責依狀態繪製;輸送帶用 `Canvas` 畫,物品是帶陰影的圓角卡片,
上面疊向量圖示(`Icons.kt` 負責對應,所以 `game/` 套件完全不依賴 Android)。
物品圖示的顏色刻意不跟地點顏色綁定,避免玩家只靠顏色比對就能過關。

## 建置與執行

需要 Android Studio(Koala 以上)或 **JDK 17–21** 與 Android SDK 35。
(專案用的 Gradle 8.10 還不支援 JDK 24 以上;如果系統預設是更新的 JDK,請把 `JAVA_HOME` 指到 JDK 17 或 21。)

```bash
./gradlew testDebugUnitTest   # 單元測試
./gradlew lintDebug           # Android lint,報告在 app/build/reports/lint-results-debug.html
./gradlew assembleDebug       # 產生 app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease     # 啟用 R8 縮小的 release 版(未簽章,約 1 MB;要上架或安裝需自行設定簽章)
```

或直接用 Android Studio 開啟專案資料夾,按 Run。minSdk 24。第一次建置時 Android Studio 會自動產生 `local.properties`(SDK 路徑,已被 git 忽略)。

關於 release 版:`allowBackup` 已關閉(排行榜與設定不會被雲端備份或搬到新手機);
`applicationId` 仍是範例用的 `com.example.campussupply`,真的要上架前需要改成自己的。

## 素材與版權

- 圖示:[Material Symbols](https://fonts.google.com/icons)(Google,Rounded、填滿樣式),授權 Apache License 2.0。
  已轉成 Android 向量圖放在 `app/src/main/res/drawable/ic_*.xml`;輸送帶、卡片、陰影與動畫以 Compose 繪製。
  Apache 2.0 授權全文:https://www.apache.org/licenses/LICENSE-2.0
- 音效:系統 `ToneGenerator` 即時合成,無音檔。
- 僅致敬原作的「分類」玩法;名稱、主題、文字皆為原創。

## AI 使用報告

見 [docs/AI_USAGE_REPORT.md](docs/AI_USAGE_REPORT.md)。
