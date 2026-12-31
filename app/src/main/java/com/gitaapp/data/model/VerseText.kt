package com.gitaapp.data.model

/*
 * Display helpers for the bundled verse text. The source data prefixes translations with the verse
 * number, joins the English commentary onto the word meanings, and has "?" where commas belong.
 */

private val VERSE_PREFIX = Regex("""^\s*(।।\s*)?\d+\.\d+(\s*[-–,&]+\s*\d+(\.\d+)?|\s+\d+\.\d+)*\.?\s*(।।)?\s*""")
private val BROKEN_COMMA = Regex("""\?(?=\s+[^A-Z\s])""")
private val SOURCE_TITLE = Regex("""^.*?By Swami Sivananda(?=\s*\d+\.\d+)""")
private val COMMENTARY_MARK = Regex("""(?:\bNo\s+[Cc]|\bC|(?<=[.a-z])C)ommentar[yY][\s:.\-–]*""")
private val AFTER_WORDS = Regex("""\(?Thus (in|ends)\b.*|Swami Sivananda did not comment.*""")
private val SPACES = Regex("""[\s\u00A0]+""")
private val WORD_PAIR = Regex("""([\u0900-\u097F][\u0900-\u097F\s\u200C\u200D'()-]*?)[\s,]+([^\u0900-\u097F]*[A-Za-z][^\u0900-\u097F]*)""")

private val HINDI_SENTENCE = Regex("""[^।]*[\u0900-\u0963][^।]*""")
private val HINDI_QUESTION = Regex(
    """(?<![\u0900-\u097F])(क्या|कैस[ेाी]|क्यों|कौन|किस|किस(को|का|के|की|से|ने|े)|किन|कहाँ|कहां|कब|कितन[ेाी])(?![\u0900-\u097F])"""
)

/**
 * Translation without the leading verse number or stray line breaks. In Hindi sentences that ask nothing,
 * a "?" is a broken comma.
 */
fun cleanTranslation(text: String): String =
    text.replaceFirst(VERSE_PREFIX, "").replace('৷', '।').replace(SPACES, " ").trim()
        .replace(HINDI_SENTENCE) { if (HINDI_QUESTION.containsMatchIn(it.value)) it.value else it.value.replace('?', ',') }

/** Notes on other readings, such as "(or लोव्यनु)". */
private val VARIANT_NOTE = Regex("""\s*\((or|var)[^)]*\)""")
private val TRAILING_NUMBER = Regex("""\|\|[^|]*\|\|\s*$""")

/** Sanskrit with proper danda marks, without notes and the trailing verse number, which screens show separately. */
fun cleanSanskrit(text: String): String =
    text.replace(VARIANT_NOTE, "").replace(TRAILING_NUMBER, "॥").replace("||", "॥").replace("|", "।").trim()

/** Transliteration without the trailing verse number, notes and stand-alone full stops. A dot inside a word is an elided "a". */
fun cleanTransliteration(text: String): String =
    text.replace(TRAILING_NUMBER, "").replace("||", "").replace(Regex("""\s+\.(?=\s|$)|\s*\([^)]*\)"""), "")
        .replace(Regex("""(?<=\p{L})\.a?(?=\p{L})"""), "’").trim()

data class WordMeaning(val word: String, val meaning: String)

/** Splits "word meaning? word meaning?…" into pairs. Text before a Sanskrit word extends the previous meaning. */
fun parseWordMeanings(raw: String): List<WordMeaning> {
    val source = raw.replaceFirst(SOURCE_TITLE, "").split(COMMENTARY_MARK, limit = 2).first()
        .replace(SPACES, " ").replace(AFTER_WORDS, "").replaceFirst(VERSE_PREFIX, "")
    val out = mutableListOf<WordMeaning>()
    source.split('?').forEach { piece ->
        val start = piece.indexOfFirst { it in '\u0900'..'\u097F' }
        val lead = (if (start < 0) piece else piece.take(start)).trim(' ', ',', '.', '(')
        val previous = out.lastOrNull()
        if (lead.isNotEmpty()) {
            if (previous == null) out += WordMeaning("", lead)
            else out[out.lastIndex] = previous.copy(meaning = "${previous.meaning}, $lead")
        }
        if (start >= 0) WORD_PAIR.findAll(piece, start).forEach { match ->
            val (word, meaning) = match.destructured
            out += WordMeaning(word.trim(), meaning.trim(' ', ',', '.'))
        }
    }
    return out
}

/** English commentary found after the word meanings, or null when the verse has none. */
fun englishCommentary(raw: String): String? =
    raw.replaceFirst(SOURCE_TITLE, "").split(COMMENTARY_MARK, limit = 2).getOrNull(1)
        ?.replace(BROKEN_COMMA, ",")?.replace(SPACES, " ")?.trim()
        ?.takeIf { it.isNotEmpty() }

/** The part of [text] around the first match of [query], cut between words. Without a match it is the beginning. */
fun searchPreview(text: String, query: String): String {
    val match = text.indexOf(query, ignoreCase = true)
    val matchEnd = if (match < 0) 0 else match + query.length
    val start = if (match <= 30) 0
        else 1 + (text.indexOf(' ', match - 30).takeIf { it in 0 until match } ?: text.lastIndexOf(' ', match))
    val limit = if (match < 0) 120 else matchEnd + 60
    val end = if (limit >= text.length) text.length
        else text.lastIndexOf(' ', limit).takeIf { it >= matchEnd } ?: text.indexOf(' ', limit).takeIf { it >= 0 } ?: text.length
    return (if (start > 0) "…" else "") + text.substring(start, end) + (if (end < text.length) "…" else "")
}
