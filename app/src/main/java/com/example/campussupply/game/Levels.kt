package com.example.campussupply.game

import kotlin.math.max

/**
 * 關卡模式的過關目標。每一種目標考驗的是不同的東西:
 * 分得多、撐得久、不能斷連擊、分數要衝高。
 */
sealed interface Goal {
    /** 目標數值(件數 / 秒數 / 連擊數 / 分數),HUD 畫進度條用。 */
    val target: Int

    /** 目前的進度,單位和 [target] 相同。 */
    fun progress(state: GameState): Int

    fun isMet(state: GameState): Boolean = progress(state) >= target

    /** 成功分對 [count] 件。 */
    data class Sort(val count: Int) : Goal {
        override val target get() = count
        override fun progress(state: GameState) = state.sorted
    }

    /** 撐過 [seconds] 秒(輸送帶凍結的時間不算)。 */
    data class Survive(val seconds: Int) : Goal {
        override val target get() = seconds
        override fun progress(state: GameState) = state.elapsed.toInt()
    }

    /** 連續分對 [streak] 件,中間不能分錯或漏接。 */
    data class Combo(val streak: Int) : Goal {
        override val target get() = streak
        override fun progress(state: GameState) = state.combo
    }

    /** 本關得到 [points] 分。 */
    data class Score(val points: Int) : Goal {
        override val target get() = points
        override fun progress(state: GameState) = state.score
    }
}

/**
 * 一個關卡的完整設定。除了數字(速度、頻率、命數)之外,還有會改變玩法的規則:
 *
 * - [bins]:本關的箱子與順序(不一定每關都有四個,也不一定從圖書館開始)。
 * - [redirects]:地點改道。例如 `LIBRARY to DORM` 代表「圖書館閉館,書本改送宿舍」,
 *   圖書館不會出現在 [bins] 裡,但書本仍會出現在輸送帶上,玩家要記得送去宿舍。
 * - [shuffleEvery]:每分對這麼多件,箱子就隨機換位置(0 = 不換)。
 * - [fog]:大霧,輸送帶上方的物品看不清楚,快到底線才認得出來。
 */
data class LevelDef(
    val number: Int,
    val bins: List<Category>,
    val goal: Goal,
    /** 輸送帶速度(整條帶子長度為 1,每秒前進的比例)。 */
    val beltSpeed: Float,
    /** 物品出現的間隔(秒)。 */
    val spawnInterval: Float,
    val lives: Int = GameEngine.START_LIVES,
    val redirects: Map<Category, Category> = emptyMap(),
    val shuffleEvery: Int = 0,
    val fog: Boolean = false,
) {
    init {
        require(bins.isNotEmpty() && bins.toSet().size == bins.size) { "關卡 $number 的箱子不可重複或為空" }
        require(redirects.keys.none { it in bins }) { "關卡 $number 已改道的地點不該還有自己的箱子" }
        require(redirects.values.all { it in bins }) { "關卡 $number 的改道目標必須是本關的箱子" }
        require(lives >= 1 && beltSpeed > 0f && spawnInterval > 0f && shuffleEvery >= 0)
    }

    /** 這一關輸送帶上會出現的地點(有箱子的,加上被改道的)。 */
    val itemCategories: Set<Category> = bins.toSet() + redirects.keys

    /** 本關會出現的物品:本關地點的物品裡,到這一關已經解鎖的那些(見 [ItemUnlocks])。 */
    val itemPool: List<ItemType> =
        ItemType.entries.filter { it.category in itemCategories && ItemUnlocks.isOpenAt(it, number) }

    /** [category] 的物品在這一關實際要送到哪個箱子。 */
    fun binFor(category: Category): Category = redirects[category] ?: category
}

/** 全部的關卡。關卡一路往上,每隔幾關就換一種玩法,避免只是「一樣的東西變快」。 */
object Levels {
    private val L = Category.LIBRARY
    private val C = Category.CAFETERIA
    private val K = Category.CLUB
    private val D = Category.DORM

    val all: List<LevelDef> = listOf(
        // 1~4:熟悉規則,一個一個加進新地點,第 4 關第一次要求連擊。
        LevelDef(1, listOf(L, C), Goal.Sort(8), beltSpeed = 0.16f, spawnInterval = 1.8f),
        LevelDef(2, listOf(L, C, K), Goal.Sort(12), beltSpeed = 0.18f, spawnInterval = 1.7f),
        LevelDef(3, listOf(C, K, D), Goal.Sort(12), beltSpeed = 0.20f, spawnInterval = 1.6f),
        LevelDef(4, listOf(L, C, K, D), Goal.Combo(8), beltSpeed = 0.22f, spawnInterval = 1.5f),
        // 5:第一個「改規則」的關卡,圖書館閉館,書要送去宿舍。
        LevelDef(5, listOf(C, K, D), Goal.Sort(15), beltSpeed = 0.24f, spawnInterval = 1.45f, redirects = mapOf(L to D)),
        // 6:期中考週,只有兩個地點但東西瘋狂湧入,考的是反應速度。
        LevelDef(6, listOf(L, C), Goal.Survive(40), beltSpeed = 0.30f, spawnInterval = 1.0f),
        // 7:只有 1 條命,一個失誤就重來。
        LevelDef(7, listOf(L, C, K, D), Goal.Sort(10), beltSpeed = 0.20f, spawnInterval = 1.6f, lives = 1),
        // 8:箱子大風吹,每分對 4 件箱子就換位置,不能再靠肌肉記憶。
        LevelDef(8, listOf(L, C, K, D), Goal.Sort(16), beltSpeed = 0.24f, spawnInterval = 1.5f, shuffleEvery = 4),
        // 9:大霧,遠處的物品要等它靠近才認得出來。
        LevelDef(9, listOf(L, C, K, D), Goal.Sort(15), beltSpeed = 0.24f, spawnInterval = 1.5f, fog = true),
        // 10:兩個箱子、四種東西,食物送社團、書送宿舍,要反過來想。
        LevelDef(10, listOf(K, D), Goal.Combo(15), beltSpeed = 0.26f, spawnInterval = 1.3f, redirects = mapOf(C to K, L to D)),
        // 11:校慶衝刺,又快又要拿高分,得靠連擊倍率。
        LevelDef(11, listOf(L, C, K, D), Goal.Score(450), beltSpeed = 0.30f, spawnInterval = 1.1f),
        // 12:畢業典禮,又快又會換位置,撐滿一分鐘。
        LevelDef(12, listOf(L, C, K, D), Goal.Survive(60), beltSpeed = 0.30f, spawnInterval = 1.1f, shuffleEvery = 6),
    )

    val count: Int get() = all.size

    fun byNumber(number: Int): LevelDef? = all.getOrNull(number - 1)
}

/**
 * 物品漸進式解鎖:每個地點一開始只有 2 種物品,越後面的關卡開放越多,第 12 關每個地點 8 種全開。
 * 同一地點的物品依 [ItemType] 宣告順序解鎖(先是原本的 4 種,再來是後加的 4 種)。
 * 玩家「已解鎖」的物品 = 已解鎖的最後一關會出現的物品,全部解鎖之後才開放無盡模式。
 */
object ItemUnlocks {
    /** 第 [level] 關每個地點開放幾種物品。 */
    fun perCategory(level: Int): Int = when {
        level <= 2 -> 2
        level <= 4 -> 3
        level <= 6 -> 4
        level <= 8 -> 5
        level <= 10 -> 6
        level <= 11 -> 7
        else -> MAX_PER_CATEGORY
    }

    /** [item] 在自己地點裡的解鎖順序(0 起算);炸彈不屬於任何地點,回傳 -1。 */
    fun tier(item: ItemType): Int {
        val category = item.category ?: return -1
        return ItemType.entries.filter { it.category == category }.indexOf(item)
    }

    /** [item] 在第幾關開始出現。 */
    fun unlockLevel(item: ItemType): Int =
        (1..Levels.count).firstOrNull { tier(item) < perCategory(it) } ?: Levels.count

    /** [item] 在第 [level] 關是否已開放。 */
    fun isOpenAt(item: ItemType, level: Int): Boolean = item.category != null && tier(item) < perCategory(level)

    /** 第 [level] 關第一次出現的物品(上一關還沒有的)。 */
    fun newAt(level: Int): List<ItemType> = sortable.filter { unlockLevel(it) == level && level > 1 }

    /** 所有要分類的物品(不含炸彈)。 */
    val sortable: List<ItemType> = ItemType.entries.filter { it.category != null }

    private const val MAX_PER_CATEGORY = 8
}

/**
 * 關卡進度:每一關目前拿到的最高星數(0 = 還沒過)。
 * 過了前一關才會解鎖下一關。純資料,存取交給 data/CampaignRepository。
 */
data class CampaignProgress(val stars: Map<Int, Int> = emptyMap()) {
    fun starsOf(level: Int): Int = stars[level] ?: 0

    fun isUnlocked(level: Int): Boolean = level == 1 || starsOf(level - 1) > 0

    val totalStars: Int get() = stars.values.sum()

    val maxStars: Int get() = Levels.count * 3

    /** 已解鎖的最後一關。 */
    val highestUnlocked: Int get() = (1..Levels.count).last { isUnlocked(it) }

    /** 玩家已解鎖(在已解鎖的關卡裡見得到)的物品。 */
    fun isItemUnlocked(item: ItemType): Boolean = ItemUnlocks.isOpenAt(item, highestUnlocked)

    val unlockedItemCount: Int get() = ItemUnlocks.sortable.count { isItemUnlocked(it) }

    /** 所有物品都解鎖後才開放無盡模式。 */
    val endlessUnlocked: Boolean get() = unlockedItemCount == ItemUnlocks.sortable.size

    /** 記下這次的成績,星數只增不減。 */
    fun withResult(level: Int, earned: Int): CampaignProgress =
        copy(stars = stars + (level to max(starsOf(level), earned)))
}
