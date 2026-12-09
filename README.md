# 校園分類大作戰 (Campus Supply Line)

Kotlin + Jetpack Compose 期末作業。致敬 Whitehouse Arcade 上的 **Supply Line**(分類/輸送帶玩法),
**只借用玩法**,主題、文字與音效皆為原創:校園裡的包裹與物品要送到正確的地點。美術是**像素風**:物品與圖示為自己畫的 16x16 像素圖,按鈕與面板使用 CC0 的 Kenney Pixel UI Pack(見文末「素材與版權」)。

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

## 專案結構

```
app/src/main/java/com/example/campussupply/
├── MainActivity.kt        進入點,依畫面狀態切換 Screen,並套用語言設定
├── GameViewModel.kt       遊戲迴圈(~60 FPS)、畫面狀態、音效與排行榜串接
├── game/
│   ├── Models.kt          Category / ItemType / Difficulty / BeltItem / GameState
│   └── GameEngine.kt      所有遊戲規則(純 Kotlin,不依賴 Android,可單元測試)
├── data/
│   ├── ScoreRepository.kt 各難度前 5 名高分
│   ├── SettingsRepository.kt  GameSettings(音效、震動、難度、語言…)的存取
│   └── SoundPlayer.kt     ToneGenerator 音效
└── ui/
    ├── Theme.kt, StartScreen.kt, PlayScreen.kt, GameOverScreen.kt, SettingsScreen.kt
    ├── Localized.kt       讓整個畫面立即改用指定語言的資源
    ├── SortFx.kt          分類回饋動畫(飛進箱子、彈回、抖動、得分飄字)
    ├── PixelUi.kt         像素風元件:九宮格背景、按鈕、面板、開關、圖示(最近鄰縮放)
    └── Icons.kt           物品 / 地點 / 技能 → 圖示資源的對應表
app/src/main/res/drawable-nodpi/px_*.png   40 張 16x16 像素圖(物品、地點、技能、UI 小圖示)
app/src/main/res/drawable-nodpi/ui_*.png   14 張 Kenney 九宮格(按鈕與面板)
docs/art/                  像素圖的產生腳本(Python)、原圖與預覽,美術規範見 docs/ART_STYLE.md
app/src/main/res/values/strings.xml, values-en/strings.xml   所有介面文字(中文 / 英文)
app/src/test/.../GameEngineTest.kt   16 個規則單元測試
```

設計重點:**規則(GameEngine)與畫面(Compose)分離**。ViewModel 每個 frame 呼叫 `engine.update(dt)`,
把不可變的 `GameState` 快照推到 `StateFlow`,Compose 只負責依狀態繪製;輸送帶用 `Canvas` 畫,物品是 Kenney 九宮格卡片,
上面疊像素圖(`Icons.kt` 負責對應,所以 `game/` 套件完全不依賴 Android)。
物品圖示的顏色刻意不跟地點顏色綁定,避免玩家只靠顏色比對就能過關。

## 建置與執行

需要 Android Studio(Koala 以上)或 JDK 17+ 與 Android SDK 35。

```bash
./gradlew testDebugUnitTest   # 單元測試
./gradlew assembleDebug       # 產生 app/build/outputs/apk/debug/app-debug.apk
```

或直接用 Android Studio 開啟專案資料夾,按 Run。minSdk 24。

## 素材與版權

- 物品、地點、技能與小圖示(`res/drawable-nodpi/px_*.png`):**自己畫的** 16x16 像素圖,
  由 `docs/art/gen_items.py`、`docs/art/gen_icons.py` 用程式產生(矩形、橢圓、線與自動描邊),無外部素材。
- 按鈕與面板(`res/drawable-nodpi/ui_*.png`):[Kenney Pixel UI Pack](https://kenney.nl/assets/pixel-ui-pack)(Kenney Vleugels,www.kenney.nl),
  授權 [CC0](https://creativecommons.org/publicdomain/zero/1.0/)(公有領域,可商用,署名非強制,這裡仍註明出處)。
  只取用其中的九宮格按鈕與面板,在 `PixelUi.kt` 以最近鄰縮放繪製;輸送帶與動畫以 Compose 繪製。
- 字型:目前使用系統預設字型(尚未換成像素字型)。
- (已移除)原本使用的 Material Symbols 向量圖示不再使用。
- 音效:系統 `ToneGenerator` 即時合成,無音檔。
- 僅致敬原作的「分類」玩法;名稱、主題、文字皆為原創。

## AI 使用報告

見 [docs/AI_USAGE_REPORT.md](docs/AI_USAGE_REPORT.md)。
