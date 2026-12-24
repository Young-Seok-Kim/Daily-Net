package com.youngs.dailynet.util

/**
 * 치는 중인 한글로 찾기. "김치"를 치는 동안 칸의 글자는 기 → 김 → 김ㅊ → 김치로 바뀌므로,
 * 글자를 자판 단위로 풀어서 견줘야 중간에 결과가 끊기지 않는다. 띄어쓰기와 대소문자는 보지 않는다.
 */
object KoreanMatch {
    private const val INITIAL = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ"
    private val VOWEL = "ㅏ ㅐ ㅑ ㅒ ㅓ ㅔ ㅕ ㅖ ㅗ ㅗㅏ ㅗㅐ ㅗㅣ ㅛ ㅜ ㅜㅓ ㅜㅔ ㅜㅣ ㅠ ㅡ ㅡㅣ ㅣ".split(' ')
    private val FINAL = " ㄱ ㄲ ㄱㅅ ㄴ ㄴㅈ ㄴㅎ ㄷ ㄹ ㄹㄱ ㄹㅁ ㄹㅂ ㄹㅅ ㄹㅌ ㄹㅍ ㄹㅎ ㅁ ㅂ ㅂㅅ ㅅ ㅆ ㅇ ㅈ ㅊ ㅋ ㅌ ㅍ ㅎ".split(' ')

    private val DOUBLE = mapOf('ㄲ' to "ㄱㄱ", 'ㄸ' to "ㄷㄷ", 'ㅃ' to "ㅂㅂ", 'ㅆ' to "ㅅㅅ", 'ㅉ' to "ㅈㅈ")

    /** 된소리는 ㅈ을 두 번 눌러 ㅉ을 만드는 자판이 있어 둘로 푼다 */
    private fun keys(c: Char): String {
        val code = c - '가'
        if (code !in 0..11171) return DOUBLE[c] ?: c.lowercase()
        val first = INITIAL[code / 588]
        val last = FINAL[code % 28]
        return (DOUBLE[first] ?: first.toString()) + VOWEL[code % 588 / 28] +
            (if (last.length == 1) DOUBLE[last[0]] ?: last else last)
    }

    /** 적은 말을 자판 단위로 푼다. 항목마다 다시 풀지 않게 한 번만 부른다 */
    fun keysOf(typed: String): String = buildString {
        typed.forEach { if (!it.isWhitespace()) append(keys(it)) }
    }

    /**
     * [text]에서 [typedKeys]([keysOf])가 시작하는 글자 순서(띄어쓰기 제외). 없으면 -1.
     * 자음 하나만 쳤을 때는 단어 첫 글자만 본다. 가운데까지 보면 "ㅂ"에 "월병"이 걸린다
     */
    fun find(text: String, typedKeys: String): Int {
        if (typedKeys.isEmpty()) return -1
        val starts = ArrayList<Int>(text.length)
        val wordStarts = HashSet<Int>()
        val all = buildString {
            text.forEachIndexed { i, c ->
                if (!c.isWhitespace()) {
                    if (i == 0 || text[i - 1].isWhitespace()) wordStarts.add(length)
                    starts.add(length)
                    append(keys(c))
                }
            }
        }
        val firstOnly = typedKeys.length == 1 && typedKeys[0] in INITIAL
        // 글자 중간부터 맞는 것은 치지 않는다
        return starts.indexOfFirst { all.startsWith(typedKeys, it) && (!firstOnly || it in wordStarts) }
    }
}
