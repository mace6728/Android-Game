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

- 分錯、或讓物品掉過底線 → 扣 1 條命(多數關卡 3 條),命用完就失敗。

### 兩種模式

- **關卡模式**(主要玩法):共 12 關,每關有自己的**目標與規則**,不只是「一樣的東西變快」。過關依掉了幾條命給 1~3 顆星(不掉命 3 星),過了前一關才解鎖下一關,星數與進度存在手機上。
- **無盡模式**:一路玩到命用完,每分對 10 件升一關(第 1 關 2 個地點,第 2 關 3 個,第 3 關起 4 個,速度與頻率逐關提高),分數記進排行榜。

### 關卡設計

| 關卡 | 目標 | 特別的地方 |
|---|---|---|
| 1 新生報到 | 分對 8 件 | 只有圖書館、餐廳,慢慢熟悉 |
| 2 社團博覽會 | 分對 12 件 | 多一個社團 |
| 3 宿舍大搬家 | 分對 12 件 | 沒有圖書館,換宿舍加入 |
| 4 全員到齊 | 連續分對 8 件 | 四個地點,斷連擊就要重來 |
| 5 圖書館閉館 | 分對 15 件 | 書本、文具**改送宿舍**(規則改道) |
| 6 期中考週 | 撐過 40 秒 | 只有兩個地點,但東西瘋狂湧入 |
| 7 完美送達 | 分對 10 件 | 只有 **1 條命** |
| 8 箱子大風吹 | 分對 16 件 | 每分對 4 件,**箱子會換位置** |
| 9 大霧來襲 | 分對 15 件 | **大霧**:上方的物品只看得到「?」 |
| 10 反過來想 | 連續分對 15 件 | 只有兩個箱子:食物送社團、書送宿舍 |
| 11 校慶衝刺 | 拿到 450 分 | 又快又要靠連擊倍率衝分 |
| 12 畢業典禮 | 撐過 60 秒 | 又快、箱子又會換位置 |

目標有四種(分對 N 件 / 撐過 N 秒 / 連擊 N 件 / 拿到 N 分),規則有改道、換位置、大霧、單命四種,可以任意組合。
所有關卡都放在 `game/Levels.kt` 的 `Levels.all`,新增一關只要多寫一行 `LevelDef(...)`;
單元測試會自動檢查每一關格式正確,而且「不犯錯的玩家」能以 3 星過關。

## 基本功能(作業要求)

- 開始畫面、遊玩畫面、遊戲結束畫面(含「再玩一次」與「回主選單」)
- 暫停(按右上角的暫停鈕、返回鍵,離開 App 時也會自動暫停)
- 設定頁:音效、震動、畫面震動、答錯提示、難度、語言(繁體中文 / English),以及清除排行榜與關卡進度

## 自行實作的特色(至少三項)

1. **連擊倍率**:連續分對累積連擊,每 5 連擊倍率 +1,最高 ×5;分錯或漏接歸零。
2. **技能系統**:每分對 6 件輪流獲得「凍結」(輸送帶停 4 秒,可從容分類)或「清場」(清掉輸送帶上所有物品,每件 +5 分),每種最多存 3 次。
3. **本機排行榜與關卡進度**:無盡模式前 5 名高分存在手機上(SharedPreferences),結束時顯示是否破紀錄,三種難度各有自己的排行榜;關卡模式的星數與解鎖進度也存在本機。
4. **內建合成音效 + 觸覺回饋**:用 `ToneGenerator` 產生音效(沒有任何音檔,無版權疑慮),分錯時震動;都可以在設定頁個別關閉。
5. **分類回饋動畫**:答對時物品飛進箱子、箱子彈一下並飄出 `+分數`;答錯時物品被彈回、箱子抖動閃紅、畫面震動並飄出 `-1` 愛心,同時讓正確的箱子亮一下,告訴玩家本來該送去哪。引擎只記錄「分了什麼、送去哪、對不對」(`GameState.lastSort`),動畫全在 UI 層。
6. **設定頁與雙語介面**:設定頁可調整音效、震動、畫面震動、答錯提示與難度(簡單 / 普通 / 困難,影響輸送帶速度與出現頻率);語言可在繁體中文與 English 之間即時切換,不需要重新啟動。所有文字都放在 `strings.xml`(`values/` 為中文、`values-en/` 為英文),設定存在 SharedPreferences,第一次啟動時跟隨系統語言。

## 專案結構

```
app/src/main/java/com/example/campussupply/
├── MainActivity.kt        進入點,依畫面狀態切換 Screen,並套用語言設定
├── GameViewModel.kt       遊戲迴圈(~60 FPS)、畫面狀態、音效與排行榜串接
├── game/
│   ├── Models.kt          Category / ItemType / Difficulty / BeltItem / GameState
│   ├── Levels.kt          關卡模式:12 個 LevelDef、四種過關目標 Goal、星數進度 CampaignProgress
│   └── GameEngine.kt      所有遊戲規則(無盡 + 關卡兩種模式,純 Kotlin,不依賴 Android,可單元測試)
├── data/
│   ├── ScoreRepository.kt 各難度前 5 名高分
│   ├── CampaignRepository.kt 關卡模式每關的最高星數
│   ├── SettingsRepository.kt  GameSettings(音效、震動、難度、語言…)的存取
│   └── SoundPlayer.kt     ToneGenerator 音效
└── ui/
    ├── Theme.kt, StartScreen.kt, PlayScreen.kt, GameOverScreen.kt, SettingsScreen.kt
    ├── LevelSelectScreen.kt, LevelResultScreen.kt   選關畫面、關卡結果(過關星星 / 失敗)
    ├── Localized.kt       讓整個畫面立即改用指定語言的資源
    ├── SortFx.kt          分類回饋動畫(飛進箱子、彈回、抖動、得分飄字)
    └── Icons.kt           物品 / 地點 / 技能 → 圖示資源的對應表
app/src/main/res/drawable/ic_*.xml   41 個向量圖示(Material Symbols;選關用的鎖頭 `ic_ui_lock` 來自 Material Icons,同為 Apache 2.0)
app/src/main/res/values/strings.xml, values-en/strings.xml   所有介面文字(中文 / 英文)
app/src/test/.../GameEngineTest.kt   16 個規則單元測試(無盡模式)
app/src/test/.../LevelEngineTest.kt  19 個關卡模式單元測試(目標、星數、改道、換位置、解鎖、每關皆可 3 星過關)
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

## 素材與版權

- 圖示:[Material Symbols](https://fonts.google.com/icons)(Google,Rounded、填滿樣式),授權 Apache License 2.0。
  已轉成 Android 向量圖放在 `app/src/main/res/drawable/ic_*.xml`;輸送帶、卡片、陰影與動畫以 Compose 繪製。
  Apache 2.0 授權全文:https://www.apache.org/licenses/LICENSE-2.0
- 音效:系統 `ToneGenerator` 即時合成,無音檔。
- 僅致敬原作的「分類」玩法;名稱、主題、文字皆為原創。

## AI 使用報告

見 [docs/AI_USAGE_REPORT.md](docs/AI_USAGE_REPORT.md)。
