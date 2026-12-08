package com.example.campussupply.game

/** 校園裡的四個收件地點。 */
enum class Category(val label: String, val emoji: String) {
    LIBRARY("圖書館", "📚"),
    CAFETERIA("餐廳", "🍱"),
    CLUB("社團", "🎸"),
    DORM("宿舍", "🛏️"),
}

/** 輸送帶上的物品種類:每個物品屬於一個地點。 */
enum class ItemType(val emoji: String, val category: Category) {
    BOOK("📖", Category.LIBRARY),
    NOTES("📝", Category.LIBRARY),
    PENCIL("✏️", Category.LIBRARY),
    TEXTBOOK("📚", Category.LIBRARY),

    BENTO("🍱", Category.CAFETERIA),
    RICE_BALL("🍙", Category.CAFETERIA),
    BURGER("🍔", Category.CAFETERIA),
    APPLE("🍎", Category.CAFETERIA),

    SOCCER("⚽", Category.CLUB),
    GUITAR("🎸", Category.CLUB),
    BASKETBALL("🏀", Category.CLUB),
    PALETTE("🎨", Category.CLUB),

    BED("🛏️", Category.DORM),
    SHIRT("👕", Category.DORM),
    SOCKS("🧦", Category.DORM),
    TEDDY("🧸", Category.DORM),
}

/** 輸送帶上的一件物品。[y] 為 0(帶子頂端)到 1(分類線)的正規化位置。 */
data class BeltItem(
    val id: Int,
    val type: ItemType,
    val y: Float,
    /** 水平位置 0..1,純粹視覺用,讓輸送帶看起來比較自然。 */
    val x: Float,
)

enum class Phase { Playing, Paused, GameOver }

/** 最近一次分類的結果,UI 用來顯示閃光與回饋。 */
enum class SortResult { None, Correct, Wrong, Missed }

/** 可使用的技能。 */
enum class Skill(val label: String, val emoji: String) {
    FREEZE("凍結", "❄️"),
    CLEAR("清場", "🧹"),
}

/** 引擎在一次操作或一個 tick 中發生的事件,給音效與觸覺回饋使用。 */
enum class GameEvent { Correct, Wrong, Missed, SkillEarned, SkillUsed, LevelUp, Shuffled, ShuffleWarning, GameOver }

/** 給 UI 繪製的不可變快照。 */
data class GameState(
    val phase: Phase = Phase.Playing,
    val items: List<BeltItem> = emptyList(),
    /** 目前由左到右的分類箱順序(長度 = 本關開放的箱子數)。 */
    val bins: List<Category> = listOf(Category.LIBRARY, Category.CAFETERIA),
    val score: Int = 0,
    val level: Int = 1,
    val lives: Int = GameEngine.START_LIVES,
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
    /** 距離下次「教室異動」的秒數;<= 警告門檻時 UI 會顯示警告。 */
    val shuffleWarning: Boolean = false,
    /** 異動剛發生後的提示剩餘秒數。 */
    val shuffledBanner: Float = 0f,
    val lastResult: SortResult = SortResult.None,
    val resultFlash: Float = 0f,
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
}
