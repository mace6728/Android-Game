# 美術規範:像素風 (Pixel Art)

> 狀態:已接進遊戲。32 件物品圖(`docs/art/items/`)、28 個地點/技能/UI 圖示(`docs/art/icons/`)與 Kenney 九宮格都已用在
> 開始、遊玩、暫停、結束與設定畫面,放在 `app/src/main/res/drawable-nodpi/`(`px_*.png` 自己畫的,`ui_*.png` 來自 Kenney)。
> 顯示元件見 `ui/PixelUi.kt`。重新產生圖片後要手動複製到 `res/drawable-nodpi/`(加 `px_` 前綴)。

## 風格定位

乾淨、明亮、可愛的**校園像素風**。保留現有的奶油底與圓角卡片版面,只把「物品與圖示」換成像素圖。
總覽圖:[`docs/art/preview_items.png`](art/preview_items.png)

## 規格

| 項目 | 規定 |
|---|---|
| 物品精靈圖 | **16x16** 像素,四周留 1px 透明邊 |
| 外框 | **1px** 深色 `#2B2B3A`(同 `Ink`),由程式自動補,確保每張粗細一致 |
| 上色 | 每個色塊最多 3 階:主色、陰影、亮部;光源固定在**左上**,陰影在右下 |
| 抗鋸齒 | **不要**。不用半透明邊、不用漸層 |
| 顯示尺寸 | 一律用**整數倍**放大(目前物品卡片內約 38dp,建議 3 倍或 4 倍) |
| 縮放濾鏡 | 最近鄰(Compose 用 `FilterQuality.None`),否則會糊 |
| 檔案格式 | PNG,命名 `item_*.png`,檔名對應 `ItemType`;接進專案時放 `res/drawable-nodpi/` |

## 物品清單

| 地點 | 物品(檔名) | 主色 |
|---|---|---|
| 圖書館 | `item_book` 書 | 青藍 |
| | `item_notes` 筆記本 | 白加紅 |
| | `item_pencil` 鉛筆 | 黃 |
| | `item_textbook` 課本 | 紫 |
| | `item_ruler` 直尺(斜放,一側有刻度) | 淺木色 |
| | `item_eraser` 橡皮擦(立體,藍色紙套) | 白加藍 |
| | `item_calculator` 計算機 | 灰加綠螢幕 |
| | `item_library_card` 借書證(大頭照、條碼) | 白加藍抬頭 |
| 餐廳 | `item_noodles` 拉麵(筷子夾麵) | 藍碗加黃麵 |
| | `item_rice_bowl` 飯糰 | 白加深灰 |
| | `item_burger` 漢堡 | 橘 |
| | `item_apple` 蘋果 | 紅 |
| | `item_bubble_tea` 珍珠奶茶 | 奶茶色加紅吸管 |
| | `item_bento` 便當(俯視) | 紅盒,白飯、玉子燒、青菜 |
| | `item_pizza` 披薩一片 | 黃起司加紅臘腸 |
| | `item_donut` 甜甜圈 | 粉紅糖霜加彩色糖粒 |
| 社團 | `item_soccer` 足球 | 白加深灰 |
| | `item_music` 音符 ♫ | 紫 |
| | `item_basketball` 籃球 | 橘 |
| | `item_palette` 調色盤加畫筆 | 淺木色加多彩顏料 |
| | `item_badminton` 羽毛球 | 白羽毛加紅束帶 |
| | `item_volleyball` 排球(三片彎曲色塊) | 白加黃藍 |
| | `item_baseball_glove` 棒球手套加球 | 木色 |
| | `item_chess` 西洋棋騎士 | 深灰 |
| 宿舍 | `item_bed` 床 | 藍被加木框 |
| | `item_shirt` T 恤 | 紅(不用黃色,避免和最前面那件的黃色卡片撞色) |
| | `item_laundry` 洗衣機 | 白加藍 |
| | `item_toy` 泰迪熊 | 木色 |
| | `item_pillow` 枕頭(四角尖尖) | 白加粉紅花紋 |
| | `item_alarm_clock` 鬧鐘 | 紅加黃鈴鐺 |
| | `item_toothbrush` 牙刷加牙膏 | 藍 |
| | `item_slippers` 室內拖鞋一雙 | 粉紅加藍鞋面 |

## 色盤

共 31 色,定義在 [`docs/art/gen_items.py`](art/gen_items.py) 的 `PALETTE`。
新增圖時**優先用現有顏色**,需要新色再加進色盤,不要隨手調色。

## 配色限制(重要)

- 物品顏色**不可跟所屬地點的顏色綁定**,避免玩家只靠顏色就能分類(同 README 的設計原則)。
  同一地點的 8 件物品盡量用不同色系,目前的分配已照這個原則。
- 已知例外:顏色重複的物品(橘:漢堡與籃球;紫:課本與吉他;黃:鉛筆與 T 恤)分屬不同地點,不會互相洩漏答案。

## 工具

```
python docs/art/gen_items.py
```

重新輸出全部物品圖與總覽圖,只用 Python 標準函式庫,不需安裝套件。
精靈圖是用程式「畫」出來的(矩形、橢圓、線、像素點),最後自動描邊;所以版權完全是自己的,沒有外部素材。

## 混用免費素材:Kenney Pixel UI Pack

按鈕、面板、勾選框等 UI 框使用 [Kenney Pixel UI Pack](https://kenney.nl/assets/pixel-ui-pack)(CC0,署名非強制,但 README 仍會標註)。
物品圖維持自己畫的。混搭預覽:[`docs/art/preview_mock_ui.png`](art/preview_mock_ui.png)

- 九宮格素材是 48x48,邊框約 4px(下緣約 7px);磚塊與物品圖同為 16x16 尺度,放大倍數共用。
- `Colored/red.png` 實際是**橘色**,對應餐廳;藍對應圖書館、綠對應社團;宿舍(紫)沒有對應色,預覽中暫用 `Ancient/grey`(偏紫的灰)。
- 預覽用的文字是 3x5 像素字型(只有英數),真正的遊戲要另外選中文字型。
- 重新輸出預覽(需要 Pillow 與下載好的 zip):`python docs/art/mock_ui.py [zip 路徑]`。Kenney 的檔案本身沒有放進專案。

## 待辦

- [ ] 4 個地點圖示(圖書館、餐廳、社團、宿舍)
- [ ] 技能圖示(凍結、清場)與愛心、星星、暫停等 UI 小圖
- [ ] 輸送帶、背景改成像素質感
- [ ] 字型換成像素字體(需確認授權)
- [ ] 在 `ItemCard` 改用 `Image` + `FilterQuality.None` 顯示物品圖,並更新 README 的素材與版權段落
- [ ] 已知可再修的細節:足球黑塊排列、吉他琴弦、漢堡下層麵包偏厚
