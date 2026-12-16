# 上架 Google Play 流程

這份文件整理從這個專案產生可上架的 AAB，到在 Play Console 送審的步驟。
標示 **（需本人操作）** 的步驟牽涉金鑰、帳號或對外發布，只能由專案擁有者自己完成。

## 0. 目前狀態

| 項目 | 狀態 |
|---|---|
| targetSdk / compileSdk 36（Android 16，Play 目前要求的最低 target） | ✅ |
| App 圖示：像素風校舍（自適應圖示 + 主題單色圖示；Android 7 用傳統圖示） | ✅ |
| Play 商店 512×512 圖示：[`docs/store/icon-512.png`](store/icon-512.png) | ✅ |
| Release 版用 R8 縮減程式碼與資源 | ✅ |
| AAB 不依語言拆分（App 內可以切換語言） | ✅ |
| 平板、折疊機（Android 16 會忽略「固定直向」）：內容最寬 640dp、置中 | ✅ |
| Firebase：Analytics、Crashlytics、匿名登入、無盡模式全球排行榜 | ✅ 程式已接好，需要 `google-services.json` |
| GitHub Actions 推 `v*` 標籤 → 簽章的 APK + AAB | ✅ 需要設定 Secrets |
| applicationId：`io.github.mace6728.campusrush`（上架後不能改；Firebase 註冊 App 時填這個） | ✅ |
| 隱私權政策：<https://mace6728.github.io/Android-Game/privacy/>（原始檔 [`privacy/index.html`](privacy/index.html)，GitHub Pages 從 main 的 `docs/` 發布） | ✅ 需開啟 GitHub Pages |
| 上傳金鑰、Firebase 專案、Play Console 帳號 | ⏳ 需本人操作 |

## 1. 建置環境

- **JDK 17–21**。Gradle 8.14 還不支援 JDK 25，用 JDK 25 會在一開始就失敗，錯誤訊息只有一行 `25.0.x`。
  Android Studio 的 Gradle JDK 選 21；命令列則設定 `JAVA_HOME` 指向 JDK 17 或 21。
- Android SDK Platform 36（第一次建置時 Gradle 會自動下載）。
- 版本為什麼停在 AGP 8.13：見 `gradle/libs.versions.toml` 開頭的說明。

## 2. Firebase（需本人操作）

1. 在 Firebase Console 建專案、註冊 Android App，**套件名稱填 `io.github.mace6728.campusrush`**（必須和 applicationId 一致）。
2. 下載 `google-services.json` 放到 `app/`（已在 `.gitignore`，不會被 commit）。
3. 啟用 **Authentication → 匿名登入** 與 **Firestore**。
4. 部署 Firestore 規則：`firebase deploy --only firestore:rules`（需要 Firebase CLI），或把專案根目錄 `firestore.rules` 的內容貼到 Console 的 Firestore → 規則。
5. 本機用 `./gradlew assembleDebug` 裝到手機，主選單出現「全球排行榜」卡片就代表接上了。事件可在 Analytics 的 DebugView 即時看（見 [ANALYTICS.md](ANALYTICS.md)）。

沒有 `google-services.json` 時 App 照樣能建置、離線遊玩，雲端功能自動停用。

## 3. 上傳金鑰（需本人操作，只做一次）

```powershell
keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

- **不要把 `upload.jks` 或密碼 commit 或傳給任何人**（`.gitignore` 已排除 `*.jks`、`*.keystore`）。
- 另外備份金鑰檔與密碼（例如放在密碼管理器）。Play 會用「Play 應用程式簽署」保管真正的發布金鑰；
  上傳金鑰遺失時可以向 Play 申請重設，但需要幾天。

## 4. 產生 AAB

### 用 GitHub Actions（建議）

在 repo 的 Settings → Secrets and variables → Actions 設定：

| Secret | 內容 |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | `upload.jks` 的 base64（PowerShell：`[Convert]::ToBase64String([IO.File]::ReadAllBytes("upload.jks"))`） |
| `ANDROID_KEYSTORE_PASSWORD` / `ANDROID_KEY_ALIAS` / `ANDROID_KEY_PASSWORD` | 對應的密碼與別名（上面範例的別名是 `upload`） |
| `GOOGLE_SERVICES_JSON_BASE64` | `app/google-services.json` 的 base64 |

然後把 `app/build.gradle.kts` 的 `versionCode` 加 1、改 `versionName`，commit 後推標籤：

```powershell
git tag v1.0.0
git push origin v1.0.0
```

GitHub Release 會附上 `CampusRush-v1.0.0.aab`，上傳到 Play Console 的就是它。

### 在本機

設定和 CI 相同的環境變數後執行：

```powershell
$env:ANDROID_KEYSTORE_PATH = "C:\path\to\upload.jks"
$env:ANDROID_KEYSTORE_PASSWORD = "..."
$env:ANDROID_KEY_ALIAS = "upload"
$env:ANDROID_KEY_PASSWORD = "..."
./gradlew bundleRelease
```

輸出：`app/build/outputs/bundle/release/app-release.aab`。

## 5. Play Console（需本人操作）

1. 建立應用程式，預設語言選「中文（台灣）」，再加英文商店資訊。
2. **應用程式內容**：
   - 隱私權政策：填 `https://mace6728.github.io/Android-Game/privacy/`。
   - 廣告：無。
   - 應用程式存取權：不需要登入（匿名登入是自動的）。
   - 內容分級：填問卷（無暴力；排行榜只顯示系統產生的名稱，玩家不能輸入文字）。
   - 目標年齡層：建議 13 歲以上（若包含 13 歲以下，Analytics 需要額外設定）。
   - **資料安全表單**：照下方第 6 節填寫。
3. **商店資訊素材**：
   - 512×512 圖示：[`docs/store/icon-512.png`](store/icon-512.png)
   - 說明文字（中英文）：[`docs/store/listing.md`](store/listing.md)
   - 手機螢幕截圖（中英文各 7 張）：[`docs/store/screenshots/`](store/screenshots/)
   - 1024×500 主題圖片：[`docs/store/feature-graphic-zh-TW.png`](store/feature-graphic-zh-TW.png)、[`feature-graphic-en-US.png`](store/feature-graphic-en-US.png)
4. 2023/11 之後建立的**個人開發者帳號**，必須先做封閉測試：**至少 12 位測試人員、連續 14 天**，才能申請正式版。
5. 先上傳到「內部測試」確認可以安裝、雲端功能正常，再進封閉測試。

## 6. 資料安全表單參考

| Play 表單類別 | 收集？ | 用途 | 來源 |
|---|---|---|---|
| 位置 → 大概位置（由 IP 推估，不用 GPS） | 是 | 數據分析 | Firebase Analytics |
| 應用程式活動 → 應用程式互動（開始 / 結束遊戲、升關、技能、暫停、設定變更） | 是 | 數據分析 | Firebase Analytics |
| 應用程式活動 → 其他動作（遊戲分數與系統產生的名稱，公開顯示在排行榜） | 是 | 應用程式功能 | Firestore |
| 應用程式資訊與效能 → 當機記錄、診斷資料 | 是 | 數據分析 | Firebase Crashlytics |
| 裝置或其他 ID（Firebase 安裝 ID、匿名使用者 ID、廣告 ID） | 是 | 應用程式功能（排行榜）、數據分析 | Firebase |

- 每一項都是「收集、不分享、非暫時處理、必要（使用者無法關閉）」。
- 帳號：遊戲不能建立帳號，也不能用外部帳號登入（匿名驗證不算帳號）。
- 傳輸過程是否加密：是（Firebase 一律使用 HTTPS）。
- 是否與第三方分享：否（Google 以服務供應商身分處理，不算分享）。
- 使用者能否要求刪除資料：可以，刪除資料連結填隱私權政策網址，裡面寫了寄信刪除排行榜紀錄的方式。
- 不收集：精確位置、聯絡人、照片、帳號名稱、電子郵件。
