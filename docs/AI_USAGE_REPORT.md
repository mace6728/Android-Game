# AI 使用報告

> 這是草稿。繳交前請補上你自己的操作截圖、你實際測試時發現的問題,以及你對程式碼的理解。
> 老師要的是「使用過程」,所以請以你自己的話修改,並確認每個段落你都能在影片裡解釋。

## 使用的工具

- Claude Code(Anthropic),在雲端環境中對話,直接讀寫專案檔案、執行 Gradle 建置與單元測試。

## 過程摘要

1. **選題**:我貼上作業要求並請 AI 看 Whitehouse Arcade 的六款遊戲。AI 讀取頁面後,依玩法分析各款的實作難度與可擴充性,
   建議做 Supply Line 類(分類/輸送帶),理由是可加自創功能的空間最大,也比較不會和同學重複。
2. **決定主題**:我選擇「校園」主題,避免直接使用原作的政治主題與素材,只借用玩法。
3. **架構設計**:AI 提出「規則引擎(純 Kotlin)」與「Compose 畫面」分離的架構,並建立 ViewModel 遊戲迴圈。
4. **實作**:AI 建立 Gradle 專案、遊戲引擎、三個畫面、排行榜與音效。
5. **測試與除錯**:
   - AI 一開始寫了 13 個單元測試(現在無盡模式引擎有 29 個、關卡模式 19 個,全部加起來 94 個),第一次跑有 2 個失敗。查看失敗訊息後發現是**測試寫法**問題(等待異動期間升級多開了一個箱子;清場測試固定推進時間可能還沒有物品),而不是遊戲規則錯誤,修正測試後全數通過。
   - 建置時遇到 Maven Central 回 HTTP 429(限流),降低 Gradle 並行度並重試後成功。
6. **尚未做的驗證**:AI 在雲端環境沒有 Android 模擬器,所以**沒有實際在手機上操作過畫面**。畫面排版、手感、難度曲線需要我自己在手機或模擬器上玩過並調整。
7. **工程面檢視**:我請 AI 從軟體工程的角度檢視整個專案,它列出的不足包括:沒有 CI、ViewModel 與資料層沒有測試且耦合具體類別、
   遊戲迴圈用 `delay(16)` 且暫停時空轉、release 沒有開縮小、沒有無障礙語意、`PlayScreen.kt` 太長、文件過時。
8. **依序修正**(每一步都先跑單元測試、lint 與組建再繼續,各自獨立 commit):
   - 加 GitHub Actions CI(單元測試、lint、debug 與 release 組建)。
   - 把儲存、音效抽成介面並從建構子注入 `GameViewModel`,補上 ViewModel 與 repository 的單元測試(用假物件、不需要 Android 環境)。
     AI 另外拿掉 dt 上限做了一次「故意弄壞」的實驗,確認測試真的會失敗,再還原。
   - 遊戲迴圈改用 Compose 的 `withFrameNanos`(`GameLoop`),ViewModel 只剩 `tick(dt)`,暫停或在背景時不再有計時器空轉。
   - release 啟用 R8 縮小(release APK 約 1 MB,debug 約 9.7 MB)、`allowBackup` 關閉、依賴改用 version catalog。
   - 把 `PlayScreen.kt`(534 行)依區塊拆成 `ui/play/` 底下的幾個檔案,並補上無障礙語意與 48dp 觸控目標,
     另外加了一個單元測試確保中英文字串的 key 與格式參數一致。
9. **這次實際驗證了什麼**:94 個單元測試、`lintDebug`、`assembleRelease` 都通過。
   AI 也在本機的 Android 模擬器(Medium_Phone,軟體繪圖,很慢)上安裝並操作了 debug 版:
   主選單、遊玩畫面、暫停、結束畫面都能正常顯示,並用 `uiautomator dump` 確認無障礙節點(例如「Score 0, Best 10」、
   「2 lives left」、「Pause」、「Front item: Notes」)。
   **沒有驗證的部分**:沒有開 TalkBack 實際聽朗讀、沒有在實機上測手感與效能(模擬器只有約 1 fps,不能代表真機)、
   設定頁的開關與語言切換沒有在模擬器上逐項操作。這些仍需要我自己在手機上確認。
10. **上架準備與 Firebase**:目標改成上架 Google Play。AI 把 targetSdk 升到 36(Play 的要求),
    並升級 AGP 8.13、Gradle 8.14、Kotlin 2.3 與 AndroidX;最新版的 AndroidX 需要 AGP 9,所以先停在相容的版本,
    並在 Dependabot 加規則擋掉那些版本。接著把 Firebase Analytics、Crashlytics、匿名登入與無盡模式的全球排行榜
    接到現有的 `Analytics` 介面與注入式的 ViewModel(沒有 `google-services.json` 時自動停用),
    加上像素風 App 圖示、平板寬螢幕置中、AAB 不拆語言,並寫了上架流程(`docs/RELEASE.md`)與隱私權政策草稿。
    過程中發現本機預設的 JDK 25 Gradle 不支援,改用 JDK 21;也發現一開始是從過時的本機 `main` 開分支,
    改成從 GitHub 最新的 `main` 重做。

## 我自己做的事(請自行填寫)

- [ ] 在模擬器/實機上遊玩並記錄問題:
- [ ] 調整的參數(速度、生成間隔、技能獲得頻率…):
- [ ] 我自己加的修改:

## 截圖

(貼上與 AI 對話的截圖、遊戲畫面截圖)

## 對話紀錄

(附上完整對話紀錄,或匯出連結)
