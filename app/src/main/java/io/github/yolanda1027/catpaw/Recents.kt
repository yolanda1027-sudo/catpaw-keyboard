package io.github.yolanda1027.catpaw

/**
 * 「最近使用」的符號／表情：釘選的照使用者排的順序放最前面，不會被擠掉；其他的照加進來的先後。
 * 已經看得到的符號再打一次不會換位置（才不會打一次就全部亂跳、找不到）。
 */
object Recents {
    /**
     * 打了 t 之後，最近使用變成什麼：
     * - 釘選的、或已經在那一頁看得到的：不動
     * - 還沒有（或被擠到看不到）：加在釘選的後面第一個，其他的往後一格，超過 cap 個就把最後一個拿掉
     */
    fun use(t: String, pins: List<String>, recent: List<String>, perPage: Int, cap: Int): List<String> {
        if (t in pins) return recent
        val visible = recent.filter { it !in pins }.take((perPage - pins.size).coerceAtLeast(0))
        if (t in visible) return recent
        return (listOf(t) + recent.filter { it != t }).take(cap)
    }

    /** 那一頁要放什麼 */
    fun shown(pins: List<String>, recent: List<String>, perPage: Int): List<String> =
        pins.take(perPage) + recent.filter { it !in pins }.take((perPage - pins.size).coerceAtLeast(0))

    /**
     * 長按選單的動作做完之後，釘選和最近使用變成什麼。
     * @return (新的釘選, 新的最近使用)；釘選滿了就回傳 null
     */
    fun apply(action: String, t: String, pins: List<String>, recent: List<String>, max: Int): Pair<List<String>, List<String>>? {
        val p = pins.toMutableList()
        var r = recent
        when (action) {
            "pin" -> {
                if (t in p) return p to r
                if (p.size >= max) return null
                p.add(t)
            }
            // 取消釘選：放回最近使用的最前面（不會一下子不見）
            "unpin" -> { p.remove(t); r = listOf(t) + r.filter { it != t } }
            "left", "right" -> {
                val i = p.indexOf(t)
                val j = i + if (action == "left") -1 else 1
                if (i >= 0 && j in p.indices) p[i] = p[j].also { p[j] = p[i] }
            }
            "remove" -> { p.remove(t); r = r.filter { it != t } }
        }
        return p to r
    }
}
