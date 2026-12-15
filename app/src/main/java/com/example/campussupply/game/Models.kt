package com.example.campussupply.game

/** 校園裡的四個收件地點。 */
enum class Category {
    LIBRARY,
    CAFETERIA,
    CLUB,
    DORM,
}

/**
 * 輸送帶上的物品種類:每個物品屬於一個地點。
 * 圖示在 UI 層(ui/Icons.kt)對應,這裡保持純 Kotlin、不依賴 Android。
 */
enum class ItemType(val category: Category?) {
    BOOK(Category.LIBRARY),
    NOTES(Category.LIBRARY),
    PENCIL(Category.LIBRARY),
    TEXTBOOK(Category.LIBRARY),
    RULER(Category.LIBRARY),
    ERASER(Category.LIBRARY),
    CALCULATOR(Category.LIBRARY),
    LIBRARY_CARD(Category.LIBRARY),

    NOODLES(Category.CAFETERIA),
    RICE_BOWL(Category.CAFETERIA),
    BURGER(Category.CAFETERIA),
    APPLE(Category.CAFETERIA),
    BUBBLE_TEA(Category.CAFETERIA),
    BENTO(Category.CAFETERIA),
    PIZZA(Category.CAFETERIA),
    DONUT(Category.CAFETERIA),

    SOCCER(Category.CLUB),
    MUSIC(Category.CLUB),
    BASKETBALL(Category.CLUB),
    PALETTE(Category.CLUB),
    BADMINTON(Category.CLUB),
    VOLLEYBALL(Category.CLUB),
    BASEBALL_GLOVE(Category.CLUB),
    CHESS(Category.CLUB),

    BED(Category.DORM),
    SHIRT(Category.DORM),
    LAUNDRY(Category.DORM),
    TOY(Category.DORM),
    PILLOW(Category.DORM),
    ALARM_CLOCK(Category.DORM),
    TOOTHBRUSH(Category.DORM),
    SLIPPERS(Category.DORM),

    /** 炸彈不屬於任何地點:點了任何箱子都會爆炸扣命,正確做法是不理它,讓它掉過分類線(不扣命)。 */
    BOMB(null),
}

/** 輸送帶上的一件物品。[y] 為 0(帶子頂端)到 1(分類線)的正規化位置。 */
data class BeltItem(
    val id: Int,
    val type: ItemType,
    val y: Float,
    /** 水平位置 0..1,純粹視覺用,讓輸送帶看起來比較自然。 */
    val x: Float,
    /** 金色物品:照樣要分到自己的地點,分對的得分 ×[GameEngine.GOLD_MULTIPLIER]。 */
    val golden: Boolean = false,
) {
    val isBomb: Boolean get() = type == ItemType.BOMB
}

/**
 * 關卡主題:從第 3 關起,奇數關會輪流抽一種主題,偶數關回到一般節奏讓玩家喘口氣,
 * 避免每一關都只是「更快一點」。參數都是倍率或機率,規則本身仍然只有「分類」。
 */
enum class LevelTheme(
    val speedFactor: Float,
    val spawnFactor: Float,
    val goldChance: Float,
    val bombChance: Float,
) {
    /** 一般關:偶爾出現金色物品;第 5 關起偶爾出現炸彈。 */
    NORMAL(1f, 1f, 0.07f, 0f),

    /** 補給潮:物品出現得很密,金色物品也比較多當作獎勵。 */
    RUSH(1f, 0.6f, 0.15f, 0f),

    /** 炸彈警報:炸彈頻繁出現,要忍住不點。 */
    BOMBS(1f, 1f, 0.07f, 0.3f),

    /** 黃金時段:很多金色物品,趁機衝分。 */
    GOLD(0.9f, 1f, 0.35f, 0f),

    /** 雙線快遞:物品只來自兩個地點,但速度更快。 */
    FOCUS(1.2f, 1f, 0.10f, 0f),
}

/**
 * [Ready] 是關卡模式開場:顯示本關目標與規則,玩家按下開始才進入 [Playing]。
 * [Won] 只會出現在關卡模式(達成目標);無盡模式只會走到 [GameOver]。
 */
enum class Phase { Ready, Playing, Paused, GameOver, Won }

/** 最近一次分類的結果,UI 用來顯示閃光與回饋。 */
enum class SortResult { None, Correct, Wrong, Missed }

/**
 * 最近一次「玩家點了分類箱」的結果,給 UI 播放飛行/彈跳/抖動動畫用。
 * [seq] 每次分類遞增,UI 靠它判斷「這是新的一次」;[item] 是被分掉的那件物品(含當時的位置);
 * [slot] 是玩家點的箱子,[correctSlot] 是正確答案的箱子(答錯時 UI 會輕輕提示),[points] 是這次得分(答錯為 0)。
 */
data class SortEffect(
    val seq: Int,
    val item: BeltItem,
    val slot: Int,
    val correct: Boolean,
    val correctSlot: Int,
    val points: Int,
)

/**
 * 最近一次「物品掉過分類線」:[items] 是剛掉下去的物品(含炸彈,位置停在底線),給 UI 播放掉落動畫。
 * [seq] 每次遞增,UI 靠它判斷「這是新的一次」。
 */
data class MissEffect(
    val seq: Int,
    val items: List<BeltItem>,
)

/** 可使用的技能。 */
enum class Skill {
    FREEZE,
    CLEAR,
}

/** 引擎在一次操作或一個 tick 中發生的事件,給音效與觸覺回饋使用。 */
enum class GameEvent { Correct, Wrong, Missed, SkillEarned, SkillUsed, LevelUp, LevelCleared, BinsShuffled, GameOver }

/**
 * 難度:[speedFactor] 乘在輸送帶速度上,[spawnFactor] 乘在物品出現的間隔上(小於 1 = 出現得更頻繁)。
 * 每個難度各自有一份排行榜,所以簡單模式的高分不會蓋過困難模式。
 */
enum class Difficulty(val speedFactor: Float, val spawnFactor: Float) {
    EASY(0.75f, 1.25f),
    NORMAL(1f, 1f),
    HARD(1.3f, 0.8f),
}

/** 給 UI 繪製的不可變快照。 */
data class GameState(
    val phase: Phase = Phase.Playing,
    val items: List<BeltItem> = emptyList(),
    /** 目前由左到右的分類箱順序(長度 = 本關開放的箱子數)。 */
    val bins: List<Category> = listOf(Category.LIBRARY, Category.CAFETERIA),
    val score: Int = 0,
    /** 無盡模式:目前打到第幾關(會一直升);關卡模式:固定是 [levelDef] 的編號。 */
    val level: Int = 1,
    val lives: Int = GameEngine.START_LIVES,
    /** 本局的生命上限,HUD 畫愛心用;有些關卡只給 1 條命。 */
    val maxLives: Int = GameEngine.START_LIVES,
    /** 關卡模式的關卡設定;無盡模式為 null。 */
    val levelDef: LevelDef? = null,
    /** 本局已經過的遊戲時間(秒,凍結時不計),「撐過 N 秒」的關卡用。 */
    val elapsed: Float = 0f,
    /** 「箱子換位置了」提示橫幅的剩餘秒數。 */
    val noticeLeft: Float = 0f,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val multiplier: Int = 1,
    val sorted: Int = 0,
    val wrong: Int = 0,
    val missed: Int = 0,
    val freezeCharges: Int = 0,
    val clearCharges: Int = 0,
    /** 凍結剩餘秒數,>0 時輸送帶停止。 */
    val freezeLeft: Float = 0f,
    /** 目前這一關的主題。 */
    val theme: LevelTheme = LevelTheme.NORMAL,
    /** 主題橫幅還要顯示幾秒(剛升關時 >0)。 */
    val themeBanner: Float = 0f,
    val lastResult: SortResult = SortResult.None,
    val resultFlash: Float = 0f,
    /** 最近一次分類的動畫資料;沒分類過時為 null。 */
    val lastSort: SortEffect? = null,
    /** 最近一次物品掉過分類線的動畫資料;沒掉過時為 null。 */
    val lastMiss: MissEffect? = null,
    /** 輸送帶累積位移,UI 拿來畫移動的條紋。 */
    val beltOffset: Float = 0f,
    /** 本局是否打破最高分(由 ViewModel 在結束時填入)。 */
    val newRecord: Boolean = false,
) {
    val accuracy: Int
        get() {
            val total = sorted + wrong + missed
            return if (total == 0) 0 else (sorted * 100f / total).toInt()
        }
    val isFrozen: Boolean get() = freezeLeft > 0f

    /** 過關評價:不掉命 3 星、掉 1 條命 2 星、其餘 1 星。沒過關(或無盡模式)為 0。 */
    val stars: Int
        get() {
            val def = levelDef ?: return 0
            if (phase != Phase.Won) return 0
            return when (def.lives - lives) {
                0 -> 3
                1 -> 2
                else -> 1
            }
        }
}
