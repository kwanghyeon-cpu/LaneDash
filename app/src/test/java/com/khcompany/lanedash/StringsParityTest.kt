package com.khcompany.lanedash

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** English (values) and Korean (values-ko) must carry the same strings with the same placeholders. */
class StringsParityTest {
    private fun strings(dir: String): Map<String, String> =
        Regex("""<string name="([^"]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(File("src/main/res/$dir/strings.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2] }

    private fun placeholders(s: String) = Regex("""%\d+\$[sd]""").findAll(s).map { it.value }.sorted().toList()

    @Test
    fun koreanAndEnglishMatch() {
        val en = strings("values") - "app_name"
        val ko = strings("values-ko")
        assertEquals(en.keys, ko.keys)
        for ((key, text) in en) assertEquals(key, placeholders(text), placeholders(ko.getValue(key)))
    }

    @Test
    fun noKoreanLeftInTheEnglishDefaults() {
        val hangul = Regex("[가-힣]")
        strings("values").forEach { (key, text) -> assertTrue(key, !hangul.containsMatchIn(text)) }
    }
}
