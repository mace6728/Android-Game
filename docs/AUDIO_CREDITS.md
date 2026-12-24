# 音效與音樂來源 (Audio credits)

Campus Rush 的所有音效與背景音樂都是本專案自己用程式合成的，**沒有使用任何外部音檔、取樣或音色庫**，不需要標示第三方來源，可以放心上架。

- 產生程式：[`docs/audio/gen_audio.py`](audio/gen_audio.py)（Python 標準函式庫，從方波、三角波、正弦波與雜訊合成）
- 編碼：ffmpeg + libvorbis 轉成單聲道、32 kHz 的 Ogg Vorbis（ffmpeg 只是編碼工具，不會把任何內容放進音檔）
- 授權：與本專案的程式碼相同，見根目錄的 [`LICENSE`](../LICENSE)
- 重新產生：`python docs/audio/gen_audio.py`（只重做某幾個：`python docs/audio/gen_audio.py sfx_tap music_loop`）

| 檔案 (`app/src/main/res/raw/`) | 用途 | 長度 | 來源 | 授權 |
| --- | --- | --- | --- | --- |
| `music_loop.ogg` | 背景音樂（主選單與遊戲中，循環播放） | 29.1 秒 | gen_audio.py 合成 | 本專案 |
| `sfx_tap.ogg` | 按鈕、開關點擊 | 0.04 秒 | gen_audio.py 合成 | 本專案 |
| `sfx_correct.ogg` | 分類正確 | 0.15 秒 | gen_audio.py 合成 | 本專案 |
| `sfx_combo.ogg` | 連擊倍率升級（每 5 連擊） | 0.26 秒 | gen_audio.py 合成 | 本專案 |
| `sfx_wrong.ogg` | 分類錯誤 | 0.22 秒 | gen_audio.py 合成 | 本專案 |
| `sfx_miss.ogg` | 物品漏接 | 0.22 秒 | gen_audio.py 合成 | 本專案 |
| `sfx_bomb.ogg` | 把炸彈分進箱子 | 0.60 秒 | gen_audio.py 合成 | 本專案 |
| `sfx_skill_earned.ogg` | 獲得技能次數 | 0.36 秒 | gen_audio.py 合成 | 本專案 |
| `sfx_freeze.ogg` | 使用「凍結」技能 | 0.47 秒 | gen_audio.py 合成 | 本專案 |
| `sfx_clear.ogg` | 使用「清場」技能 | 0.38 秒 | gen_audio.py 合成 | 本專案 |
| `sfx_level_up.ogg` | 無盡模式升級 | 0.51 秒 | gen_audio.py 合成 | 本專案 |
| `sfx_shuffle.ogg` | 箱子換位 | 0.28 秒 | gen_audio.py 合成 | 本專案 |
| `sfx_level_clear.ogg` | 關卡過關 | 1.10 秒 | gen_audio.py 合成 | 本專案 |
| `sfx_new_record.ogg` | 無盡模式破紀錄（取代結束音效） | 1.14 秒 | gen_audio.py 合成 | 本專案 |
| `sfx_game_over.ogg` | 遊戲結束 / 關卡失敗 | 1.44 秒 | gen_audio.py 合成 | 本專案 |
| `sfx_star.ogg` | 結算頁星星出現（每顆音高遞增） | 0.35 秒 | gen_audio.py 合成 | 本專案 |

全部音檔合計約 300 KiB。

## 新增音檔的規則

只接受 CC0 / 公有領域，或本專案自己產生的聲音。需要標示作者（CC-BY 等）或授權不清楚的素材，加入前要先和專案負責人確認，並在上表記下來源網址與授權。
