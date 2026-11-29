package xyz.nulldev.androidcompat.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SafePathTest {
    private fun byteLength(value: String) = value.toByteArray(Charsets.UTF_8).size

    @Test
    fun truncationDoesNotLeaveTrailingSpaceOrDot() {
        // Real title whose 240 byte truncation used to end with " " - windows then created the folder
        // without the space and every write to the original path failed with "Invalid file path".
        val title =
            "[にゅう工房 (ころもたけ)] 常識改変♪今からセックスするの!EX 避妊なしでガンガン中出ししてもらうから" +
                "｜改变常识♪我现在就要去做爱了!他要不避孕地狠狠中出我呢 [中国翻訳] [DL版]"

        val name = SafePath.buildValidFilename(title)

        assertTrue(byteLength(name) <= 240)
        assertFalse(name.endsWith(" "), "truncated name must not end with a space: >$name<")
        assertFalse(name.endsWith("."), "truncated name must not end with a dot: >$name<")
    }

    @Test
    fun trailingSpacesAndDotsAreStrippedBeforeTruncation() {
        assertEquals("abc", SafePath.buildValidFilename("abc "))
        assertEquals("abc", SafePath.buildValidFilename("abc..."))
        assertEquals("abc", SafePath.buildValidFilename(" . abc . "))
    }

    @Test
    fun namesThatNeedNoCleaningAreUnchanged() {
        assertEquals(
            "[クラムボン (ベンゾウ)] 家出ギャルを拾ったらハーレムになった話",
            SafePath.buildValidFilename("[クラムボン (ベンゾウ)] 家出ギャルを拾ったらハーレムになった話"),
        )
    }

    @Test
    fun invalidCharactersAndEmptyNamesAreHandled() {
        assertEquals("a_b_c", SafePath.buildValidFilename("a/b\\c"))
        assertEquals("(invalid)", SafePath.buildValidFilename("..."))
        assertTrue(byteLength(SafePath.buildValidFilename("あ".repeat(200))) <= 240)
    }
}
