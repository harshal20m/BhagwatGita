package com.gitaapp.data.model

/*
 * The traditional wording around a recited chapter, and the split of a chapter into book pages.
 */

private val ORDINALS = listOf(
    "प्रथमो", "द्वितीयो", "तृतीयो", "चतुर्थो", "पञ्चमो", "षष्ठो", "सप्तमो", "अष्टमो", "नवमो", "दशमो", "एकादशो", "द्वादशो",
    "त्रयोदशो", "चतुर्दशो", "पञ्चदशो", "षोडशो", "सप्तदशो", "अष्टादशो"
)

/** "अथ प्रथमोऽध्यायः", said before the first shloka. */
fun chapterOpening(chapter: Int) = "अथ ${ORDINALS[chapter - 1]}ऽध्यायः"

/** The closing sentence of a chapter. Vowels that meet are joined, as they are when spoken. */
fun chapterClosing(chapter: Int, name: String): String {
    val ordinal = ORDINALS[chapter - 1]
    val naama = when (ordinal.first()) {
        'अ'  -> "नामा" + ordinal.drop(1)
        'ए'  -> "नामै" + ordinal.drop(1)
        else -> "नाम $ordinal"
    }
    val title = if (name.first() == 'अ') "ऽ" + name.drop(1) else " $name"
    return "ॐ तत्सदिति श्रीमद्भगवद्गीतासूपनिषत्सु ब्रह्मविद्यायां योगशास्त्रे श्रीकृष्णार्जुनसंवादे${title}ो ${naama}ऽध्यायः ॥"
}

private fun devanagariNumber(n: Int) = n.toString().map { '०' + (it - '0') }.joinToString("")

/** The lines of a shloka as a book prints them, with its number at the end. */
fun reciteLines(sanskrit: String, verse: Int): List<String> =
    "${cleanSanskrit(sanskrit).trimEnd('॥', ' ')} ॥ ${devanagariNumber(verse)} ॥".lines().map { it.trim() }

/** True for "अर्जुन उवाच" and the like, which name the speaker. */
fun isSpeakerLine(line: String): Boolean =
    line.trimEnd('।', ' ').let { it.endsWith(" उवाच") || it == "श्रीभगवानुवाच" }

/** Fills pages of [pageHeight] with blocks of the given [heights], in order and never splitting a block. */
fun fillPages(heights: List<Int>, pageHeight: Int, gap: Int): List<IntRange> {
    val pages = mutableListOf<IntRange>()
    var first = 0
    var used = 0
    heights.forEachIndexed { i, height ->
        if (i > first && used + gap + height > pageHeight) {
            pages += first until i
            first = i
        }
        used = if (i == first) height else used + gap + height
    }
    if (heights.isNotEmpty()) pages += first..heights.lastIndex
    return pages
}
