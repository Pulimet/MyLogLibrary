package net.alexandroid.utils.mylogkt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogFormatterTest {
    private val base = LogConfig(isTimeVisible = false)

    private fun frame(cls: String, method: String = "run") = StackTraceElement(cls, method, "F.kt", 1)

    @Test
    fun findCaller_handlesNullEmptyAndLibraryOnlyStacks() {
        assertNull(LogFormatter.findCaller(null))
        assertNull(LogFormatter.findCaller(emptyArray()))
        val lib = frame("net.alexandroid.utils.mylogkt.MyLogKt")
        val libFile = frame("net.alexandroid.utils.mylogkt.MyLogKtKt")
        assertNull(LogFormatter.findCaller(arrayOf(lib, libFile)))
    }

    @Test
    fun findCaller_skipsOnlyExactLibraryClasses() {
        val stack = arrayOf(
            frame("net.alexandroid.utils.mylogkt.MyLogKt"),
            frame("net.alexandroid.utils.mylogkt.MyLogKtKt"),
            frame("com.app.MyLogKtHelper", "go")
        )
        assertEquals("com.app.MyLogKtHelper", LogFormatter.findCaller(stack)?.className)
    }

    @Test
    fun resolveTag_coversAllModes() {
        assertEquals("MyLog", LogFormatter.resolveTag(base, null))
        assertEquals("MyLog>X", LogFormatter.resolveTag(base, "X"))
        assertEquals("X", LogFormatter.resolveTag(base.copy(customTagMode = CustomTagMode.REPLACE), "X"))
        assertEquals("MyLog", LogFormatter.resolveTag(base.copy(customTagMode = CustomTagMode.REPLACE), null))
    }

    @Test
    fun truncate_coversAllBranches() {
        assertEquals("abc", LogFormatter.truncate("abc", 3, "…"))
        assertEquals("abcd…", LogFormatter.truncate("abcdefgh", 5, "…"))
        assertEquals("a…", LogFormatter.truncate("abcdefgh", 2, "…"))
        assertEquals("a", LogFormatter.truncate("abcdefgh", 1, "…"))
        assertEquals("", LogFormatter.truncate("abc", -1, "…"))
        assertEquals("abcd", LogFormatter.truncate("abcdefgh", 4, ""))
    }

    @Test
    fun format_classMethodAndMessageArePadded() {
        val out = LogFormatter.format(base, frame("com.app.Foo", "bar"), "hi", null, 0L, "main")
        assertEquals("Foo             # bar()            => hi", out)
    }

    @Test
    fun format_emptyMessageHasNoArrow() {
        val out = LogFormatter.format(base, frame("com.app.Foo", "bar"), "", null, 0L, "main")
        assertEquals("Foo             # bar()            ", out)
    }

    @Test
    fun format_truncatesLongNamesWithMarker() {
        val cfg = base.copy(classNameLength = 6, methodNameLength = 5, isSpacingEnabled = false)
        val out = LogFormatter.format(cfg, frame("com.app.Foobarbaz", "bazqux"), "m", null, 0L, "main")
        assertEquals("Fooba… # bazq…()=> m", out)
    }

    @Test
    fun format_doesNotTruncateWhenWrapDisabled() {
        val cfg = base.copy(classNameLength = 3, methodNameLength = 2, isLengthShouldWrap = false, isSpacingEnabled = false)
        val out = LogFormatter.format(cfg, frame("com.app.Foobar", "bazqux"), "m", null, 0L, "main")
        assertEquals("Foobar # bazqux()=> m", out)
    }

    @Test
    fun format_packageNameIsStrippedWhenVisible() {
        val cfg = base.copy(isPackageNameVisible = true, packageName = "com.app", isMethodNameVisible = false, packageAndClassNameLength = 8)
        val out = LogFormatter.format(cfg, frame("com.app.sub.Foo"), "m", null, 0L, "main")
        assertEquals(".sub.Foo # => m", out)
    }

    @Test
    fun format_hidesClassAndMethodWhenDisabledOrMissing() {
        val cfg = base.copy(isClassNameVisible = false, isMethodNameVisible = false)
        assertEquals("=> m", LogFormatter.format(cfg, frame("com.app.Foo"), "m", null, 0L, "main"))
        assertEquals("=> m", LogFormatter.format(base, null, "m", null, 0L, "main"))
    }

    @Test
    fun format_threadNameIsPaddedButNeverTruncated() {
        val cfg = base.copy(isThreadNameVisible = true, isClassNameVisible = false, isMethodNameVisible = false)
        assertEquals("T:ab     | => m", LogFormatter.format(cfg, null, "m", null, 0L, "ab"))
        assertEquals("T:long-thread-name | => m", LogFormatter.format(cfg, null, "m", null, 0L, "long-thread-name"))
        val noSpacing = cfg.copy(isSpacingEnabled = false)
        assertEquals("T:ab | => m", LogFormatter.format(noSpacing, null, "m", null, 0L, "ab"))
    }

    @Test
    fun format_timeUsesPatternAndRefreshesCache() {
        val cfg = LogConfig(isClassNameVisible = false, isMethodNameVisible = false, timeFormat = "yyyy")
        val first = LogFormatter.format(cfg, null, "m", null, 0L, "t")
        assertTrue(first.matches(Regex("19(69|70) - => m")))
        val second = LogFormatter.format(cfg.copy(timeFormat = "'x'"), null, "m", null, 0L, "t")
        assertEquals("x - => m", second)
        assertEquals(second, LogFormatter.format(cfg.copy(timeFormat = "'x'"), null, "m", null, 0L, "t"))
    }

    @Test
    fun format_appendsThrowableStackTrace() {
        val out = LogFormatter.format(base, null, "boom", IllegalStateException("x"), 0L, "main")
        assertTrue(out.startsWith("=> boom\n Throwable: java.lang.IllegalStateException: x"))
        assertTrue(out.contains("LogFormatterTest"))
    }

    @Test
    fun chunk_keepsShortTextWhole() {
        assertEquals(listOf("short"), LogFormatter.chunk("short", 10))
        assertEquals(listOf(""), LogFormatter.chunk("", 10))
    }

    @Test
    fun chunk_splitsOnLineBoundariesAndLosesNothing() {
        val text = "aaaa\nbbbb\ncccc"
        val chunks = LogFormatter.chunk(text, 6)
        assertEquals(listOf("aaaa\n", "bbbb\n", "cccc"), chunks)
        assertEquals(text, chunks.joinToString(""))
    }

    @Test
    fun chunk_hardSplitsLinesLongerThanTheLimit() {
        val text = "x".repeat(25)
        val chunks = LogFormatter.chunk(text, 10)
        assertEquals(listOf(10, 10, 5), chunks.map { it.length })
        assertEquals(text, chunks.joinToString(""))
    }

    @Test
    fun findCaller_usesRealLibraryClassNames() {
        val stack = arrayOf(
            frame(MyLogKt::class.java.name),
            frame(MyLogKt::class.java.name + "Kt"),
            frame("com.app.Caller", "go")
        )
        assertEquals("com.app.Caller", LogFormatter.findCaller(stack)?.className)
    }
}
