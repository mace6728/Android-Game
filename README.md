# Campus Rush

Kotlin + Jetpack Compose 期末作業。致敬 Whitehouse Arcade 上的 **Supply Line**(分類/輸送帶玩法),
**只借用玩法**,主題、文字與音效皆為原創:校園裡的包裹與物品要送到正確的地點。美術是**像素風**:物品與圖示為自己畫的 16x16 像素圖,按鈕與面板使用 CC0 的 Kenney Pixel UI Pack(見文末「素材與版權」)。

## 玩法

物品從輸送帶頂端落下,點畫面下方的地點,把**最靠近紅色底線**(黃色卡片)的那一件送到正確的地方。

| 物品 | 地點 |
|---|---|
| 書本、筆記、鉛筆、課本 | 圖書館 |
| 麵、飯、漢堡、蘋果 | 餐廳 |
| 足球、音樂、籃球、調色盤 | 社團 |
| 床、衣服、洗衣、玩具 | 宿舍 |

- 分錯、或讓物品掉過底線 → 扣 1 條命(多數關卡 3 條),命用完就失敗。

### 兩種模式

- **關卡模式**(主要玩法):共 12 關,每關有自己的**目標與規則**,不只是「一樣的東西變快」。過關依掉了幾條命給 1~3 顆星(不掉命 3 星),過了前一關才解鎖下一關,星數與進度存在手機上。
- **無盡模式**:一路玩到命用完,每分對 10 件升一關(第 1 關 2 個地點,第 2 關 3 個,第 3 關起 4 個,速度與頻率逐關提高),分數記進排行榜。
  無盡模式另有**特殊物品**:**金色物品**(星星徽章)分對得 3 倍分數;**炸彈**不屬於任何地點,點了就爆炸扣命,正確做法是不理它,讓它掉過底線(不扣命)。
  第 3 關起奇數關會抽一種**關卡主題**(補給潮、炸彈警報、黃金時段、雙線快遞),偶數關是一般關讓玩家喘口氣。關卡模式的規則由每一關自己決定,不會出現特殊物品與主題。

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
6. **特殊物品與關卡主題**:避免每一關都只是「更快一點」。金色物品是風險之外的獎勵(分數 ×3),炸彈則是「忍住不點」的反向操作,逼玩家看清楚再出手。第 3 關起奇數關會抽主題——**補給潮**(物品變密)、**炸彈警報**(炸彈頻繁)、**黃金時段**(金色物品很多)、**雙線快遞**(只出現兩個地點但更快),主題不會連續重複,輸送帶會染上主題色並顯示橫幅。規則全在 `GameEngine`(`LevelTheme`、`nextTheme`),畫面只負責繪製。
7. **設定頁與雙語介面**:設定頁可調整音效、震動、畫面震動、答錯提示與難度(簡單 / 普通 / 困難,影響輸送帶速度與出現頻率);語言可在繁體中文與 English 之間即時切換,不需要重新啟動。所有文字都放在 `strings.xml`(`values/` 為中文、`values-en/` 為英文),設定存在 SharedPreferences,第一次啟動時跟隨系統語言。
8. **無障礙(TalkBack)**:所有可點的元件都有角色與說明(按鈕、開關、單選);輸送帶對 TalkBack 是單一節點,只朗讀「最前面的物品是什麼」並在換成下一件時自動再唸一次,
   分數、最高分與剩餘命數各合成一句話;分類箱會說明「把最前面的物品送到這裡」;可點的目標至少 48dp,按鈕高度能隨系統字體放大。
   尚未處理:地點箱子上的白字對橘色底的對比度偏低(約 2:1),以及沒有色盲專用模式。

## 專案結構

```
app/src/main/java/com/example/campussupply/
├── MainActivity.kt        進入點,依畫面狀態切換 Screen,並套用語言設定
├── GameViewModel.kt       畫面狀態與遊戲進度(`tick(dt)` 推進);儲存與音效由建構子注入(正式組裝見 factory)
├── game/
│   ├── Models.kt          Category / ItemType / Difficulty / LevelTheme / BeltItem / GameState
│   ├── Levels.kt          關卡模式:12 個 LevelDef、四種過關目標 Goal、星數進度 CampaignProgress
│   └── GameEngine.kt      所有遊戲規則(無盡 + 關卡兩種模式,純 Kotlin,不依賴 Android,可單元測試)
├── data/
│   ├── Analytics.kt       玩家行為事件的出口(有 Firebase 設定檔時送 Firebase Analytics,否則只寫 Logcat,見 docs/ANALYTICS.md)
│   ├── CloudServices.kt   Firebase 入口(匿名登入、Crashlytics);沒有 google-services.json 時全部停用
│   ├── GlobalLeaderboard.kt   無盡模式的 Firestore 全球排行榜
│   ├── Stores.kt          ScoreStore / SettingsStore / CampaignStore / SoundEffects 介面(ViewModel 只依賴這些)
│   ├── ScoreRepository.kt 各難度前 5 名高分
│   ├── CampaignRepository.kt 關卡模式每關的最高星數
│   ├── SettingsRepository.kt  GameSettings(音效、震動、難度、語言…)的存取
│   └── SoundPlayer.kt     ToneGenerator 音效
└── ui/
    ├── Theme.kt           色彩與共用尺寸(Dimens)
    ├── StartScreen.kt, GameOverScreen.kt, SettingsScreen.kt
    ├── LevelSelectScreen.kt, LevelResultScreen.kt   選關畫面、關卡結果(過關星星 / 失敗)
    ├── GameLoop.kt        用 Compose frame clock(withFrameNanos)驅動遊戲,暫停 / 背景時完全停止
    ├── Localized.kt       讓整個畫面立即改用指定語言的資源
    ├── PixelUi.kt         像素風元件:九宮格背景、按鈕、面板、開關、圖示(最近鄰縮放)
    ├── Icons.kt           物品 / 地點 / 技能 → 圖示與文字資源的對應表
    └── play/              遊玩畫面,依區塊拆開
        ├── PlayScreen.kt  把各區塊排在一起,協調分類回饋(位置、飛行、畫面震動)
        ├── Hud.kt, GoalBar.kt, Belt.kt, SkillBar.kt, BinRow.kt, PauseOverlay.kt, LevelIntro.kt
        └── SortFx.kt      分類回饋動畫(飛進箱子、彈回、抖動、得分飄字)
app/src/main/res/drawable-nodpi/px_*.png   43 張 16x16 像素圖(物品、地點、技能、UI 小圖示)
app/src/main/res/drawable-nodpi/ui_*.png   14 張 Kenney 九宮格(按鈕與面板)
docs/art/                  像素圖的產生腳本(Python)、原圖與預覽,美術規範見 docs/ART_STYLE.md
app/src/main/res/values/strings.xml, values-en/strings.xml   所有介面文字(中文 / 英文)
app/proguard-rules.pro               release 版的 R8 規則(目前不需要額外規則)
gradle/libs.versions.toml            依賴與外掛版本集中在這裡(version catalog)
app/src/test/                        94 個單元測試:GameEngineTest(規則)、LevelEngineTest(關卡模式:目標、星數、改道、換位置、解鎖、每關皆可 3 星過關)、GameViewModelTest(tick、排行榜、設定)、
                                     ScoreRepositoryTest / SettingsRepositoryTest、StringResourcesTest(中英文字串對應);
                                     Fakes.kt 是假的儲存與音效
.github/workflows/ci.yml             每次 push / PR 自動跑單元測試、lint、debug 與 release 組建
```

設計重點:**規則(GameEngine)與畫面(Compose)分離**。ViewModel 每個畫面更新(`GameLoop`)呼叫 `engine.update(dt)`,
把不可變的 `GameState` 快照推到 `StateFlow`,Compose 只負責依狀態繪製;輸送帶用 `Canvas` 畫,物品是 Kenney 九宮格卡片,
上面疊像素圖(`Icons.kt` 負責對應,所以 `game/` 套件完全不依賴 Android)。
物品圖示的顏色刻意不跟地點顏色綁定,避免玩家只靠顏色比對就能過關。

## 建置與執行

需要 Android Studio(Narwhal 以上)或 **JDK 17–21** 與 Android SDK 36。
(專案用的 Gradle 8.14 還不支援 JDK 25;如果系統預設是更新的 JDK,請把 `JAVA_HOME` 指到 JDK 17 或 21。)

雲端功能(Firebase Analytics、Crashlytics、全球排行榜)需要把自己 Firebase 專案的 `google-services.json` 放到 `app/`;
沒有這個檔案時 App 照樣能建置、離線遊玩,雲端功能自動停用。設定方式見 [docs/ANALYTICS.md](docs/ANALYTICS.md)。

```bash
./gradlew testDebugUnitTest   # 單元測試
./gradlew lintDebug           # Android lint,報告在 app/build/reports/lint-results-debug.html
./gradlew assembleDebug       # 產生 app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease     # 啟用 R8 縮小的 release 版(未簽章,約 1 MB;要上架或安裝需自行設定簽章)
```

或直接用 Android Studio 開啟專案資料夾,按 Run。minSdk 24。第一次建置時 Android Studio 會自動產生 `local.properties`(SDK 路徑,已被 git 忽略)。

關於 release 版:`allowBackup` 已關閉(排行榜與設定不會被雲端備份或搬到新手機);
`applicationId` 是 `io.github.mace6728.campusrush`(上架後不能再改;程式內部的 package 仍是 `com.example.campussupply`,玩家看不到)。

## CI / CD

使用 GitHub Actions(`.github/workflows/`):

- **CI**(`ci.yml`):push 到 `main` 與每個 Pull Request 都會跑單元測試 + `assembleDebug`(產出 debug APK 可從該次 run 的 Artifacts 下載),以及另一個 job 跑 Android lint。
- **Release**(`release.yml`):推送 `v*` 標籤即自動建置 APK、上架用的 AAB,並建立 GitHub Release:
  ```bash
  git tag v1.0.1 && git push origin v1.0.1
  ```
  若 repo 設定了 `ANDROID_KEYSTORE_BASE64`、`ANDROID_KEYSTORE_PASSWORD`、`ANDROID_KEY_ALIAS`、`ANDROID_KEY_PASSWORD` 四個 Secrets,發佈的是簽章的 release APK;沒設定則退而發佈 debug APK。
  另外設定 `GOOGLE_SERVICES_JSON_BASE64`(`app/google-services.json` 的 base64)時,發佈的版本才會啟用 Firebase。
  產生 keystore 並轉成 base64:`keytool -genkeypair -v -keystore release.jks -alias campus -keyalg RSA -keysize 2048 -validity 10000` 然後 `base64 -w0 release.jks`。**keystore 本身不要提交進 repo。**
- **Dependabot**(`dependabot.yml`):每週檢查 GitHub Actions 與 Gradle 依賴更新,各合併成一個 PR。
  需要 AGP 9 / compileSdk 37 的 AndroidX 新版本先被排除,等做 AGP 9 遷移時再打開。

發版前記得先調整 `app/build.gradle.kts` 的 `versionCode` / `versionName`。
上架 Google Play 的完整流程見 [docs/RELEASE.md](docs/RELEASE.md),隱私權政策公開在 <https://mace6728.github.io/Android-Game/privacy/>(原始檔 [docs/privacy/index.html](docs/privacy/index.html))。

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
