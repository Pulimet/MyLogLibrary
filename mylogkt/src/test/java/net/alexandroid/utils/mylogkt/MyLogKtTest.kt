package net.alexandroid.utils.mylogkt

import android.util.Log
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MyLogKtTest {
    private class Entry(val level: Int, val tag: String, val message: String)

    private val entries = mutableListOf<Entry>()
    private val originalPrinter = MyLogKt.printer
    private val originalClock = MyLogKt.clock

    @Before
    fun setUp() {
        MyLogKt.configure {
            LogConfig(isLogsShown = true, isTimeVisible = false, isSpacingEnabled = false)
        }
        MyLogKt.printer = LogPrinter { level, tag, message -> entries.add(Entry(level, tag, message)) }
        MyLogKt.clock = { 0L }
    }

    @After
    fun tearDown() {
        MyLogKt.configure { LogConfig() }
        MyLogKt.printer = originalPrinter
        MyLogKt.clock = originalClock
    }

    @Test
    fun defaultsKeepLogsDisabled() {
        assertFalse(LogConfig().isLogsShown)
        MyLogKt.configure { LogConfig() }
        logD("hidden")
        assertTrue(entries.isEmpty())
    }

    @Test
    fun allFunctionsMapToExpectedLevels() {
        logV("m"); logD("m"); logI("m"); logW("m"); logE("m"); logA("m")
        verbose("m"); debug("m"); info("m"); warn("m")
        val expected = listOf(
            Log.VERBOSE, Log.DEBUG, Log.INFO, Log.WARN, Log.ERROR, Log.ASSERT,
            Log.VERBOSE, Log.DEBUG, Log.INFO, Log.WARN
        )
        assertEquals(expected, entries.map { it.level })
    }

    @Test
    fun lazyVariantsMapToLevelsAndAreSkippedWhenDisabled() {
        logV { "m" }; logD { "m" }; logI { "m" }; logW { "m" }; logE { "m" }; logA { "m" }
        assertEquals(
            listOf(Log.VERBOSE, Log.DEBUG, Log.INFO, Log.WARN, Log.ERROR, Log.ASSERT),
            entries.map { it.level }
        )

        entries.clear()
        MyLogKt.isLogsShown = false
        var evaluated = false
        logV { evaluated = true; "m" }; logD { evaluated = true; "m" }; logI { evaluated = true; "m" }
        logW { evaluated = true; "m" }; logE { evaluated = true; "m" }; logA { evaluated = true; "m" }
        assertFalse(evaluated)
        assertTrue(entries.isEmpty())
    }

    @Test
    fun callerIsTheUserClassAndMethod() {
        logD("hello")
        val message = entries.single().message
        assertTrue(message, message.startsWith("MyLogKtTest # callerIsTheUse"))
        assertTrue(message, message.endsWith("=> hello"))
    }

    @Test
    fun lazyVariantAlsoReportsTheUserClass() {
        logD { "lazy" }
        assertTrue(entries.single().message.startsWith("MyLogKtTest # "))
    }

    @Test
    fun callerIsOmittedWhenClassAndMethodAreHidden() {
        MyLogKt.isClassNameVisible = false
        MyLogKt.isMethodNameVisible = false
        logD("only")
        assertEquals("=> only", entries.single().message)
    }

    @Test
    fun customTagIsAppendedOrReplacedPerMode() {
        logD("a", "Custom")
        MyLogKt.customTagMode = CustomTagMode.REPLACE
        logD("b", "Custom")
        logD("c")
        assertEquals(listOf("MyLog>Custom", "Custom", "MyLog"), entries.map { it.tag })
    }

    @Test
    fun throwableIsIncluded() {
        logE("bad", t = RuntimeException("oops"))
        assertTrue(entries.single().message.contains("Throwable: java.lang.RuntimeException: oops"))
    }

    @Test
    fun timeComesFromTheClock() {
        MyLogKt.isTimeVisible = true
        MyLogKt.timeFormat = "'t='S"
        MyLogKt.clock = { 42L }
        MyLogKt.isClassNameVisible = false
        MyLogKt.isMethodNameVisible = false
        logD("x")
        assertEquals("t=42 - => x", entries.single().message)
    }

    @Test
    fun formattingFailureFallsBackToPlainMessage() {
        MyLogKt.isTimeVisible = true
        MyLogKt.clock = { throw IllegalStateException("clock") }
        logD("still logged")
        assertEquals("still logged", entries.single().message)
    }

    @Test
    fun configureReplacesAllSettingsAtomically() {
        MyLogKt.configure { copy(tag = "T", classNameLength = 3, methodNameLength = 4) }
        assertEquals("T", MyLogKt.config.tag)
        assertEquals(3, MyLogKt.config.classNameLength)
        assertEquals(4, MyLogKt.config.methodNameLength)
        assertTrue(MyLogKt.config.isLogsShown)
    }

    @Test
    fun propertyAccessorsReadAndWriteTheConfig() {
        MyLogKt.tag = "A"; assertEquals("A", MyLogKt.tag)
        MyLogKt.customTagMode = CustomTagMode.REPLACE; assertEquals(CustomTagMode.REPLACE, MyLogKt.customTagMode)
        MyLogKt.packageName = "p"; assertEquals("p", MyLogKt.packageName)
        MyLogKt.isLogsShown = false; assertFalse(MyLogKt.isLogsShown)
        MyLogKt.isThreadNameVisible = true; assertTrue(MyLogKt.isThreadNameVisible)
        MyLogKt.isTimeVisible = true; assertTrue(MyLogKt.isTimeVisible)
        MyLogKt.isPackageNameVisible = true; assertTrue(MyLogKt.isPackageNameVisible)
        MyLogKt.isClassNameVisible = false; assertFalse(MyLogKt.isClassNameVisible)
        MyLogKt.isMethodNameVisible = false; assertFalse(MyLogKt.isMethodNameVisible)
        MyLogKt.isSpacingEnabled = true; assertTrue(MyLogKt.isSpacingEnabled)
        MyLogKt.isLengthShouldWrap = false; assertFalse(MyLogKt.isLengthShouldWrap)
        MyLogKt.truncationMarker = "~"; assertEquals("~", MyLogKt.truncationMarker)
        MyLogKt.classNameLength = 1; assertEquals(1, MyLogKt.classNameLength)
        MyLogKt.packageAndClassNameLength = 2; assertEquals(2, MyLogKt.packageAndClassNameLength)
        MyLogKt.methodNameLength = 3; assertEquals(3, MyLogKt.methodNameLength)
        MyLogKt.threadNameLength = 4; assertEquals(4, MyLogKt.threadNameLength)
        MyLogKt.timeFormat = "HH"; assertEquals("HH", MyLogKt.timeFormat)
    }

    @Test
    fun concurrentConfigurationNeverLosesUpdates() {
        val threads = (1..8).map { i ->
            Thread { repeat(200) { MyLogKt.configure { copy(classNameLength = classNameLength + 1) } } }
        }
        val before = MyLogKt.config.classNameLength
        threads.forEach { it.start() }
        threads.forEach { it.join() }
        assertEquals(before + 8 * 200, MyLogKt.config.classNameLength)
    }

    @Test
    fun aliasLazyVariantsMapToLevelsAndAreSkippedWhenDisabled() {
        verbose { "m" }; debug { "m" }; info { "m" }; warn { "m" }
        assertEquals(listOf(Log.VERBOSE, Log.DEBUG, Log.INFO, Log.WARN), entries.map { it.level })

        entries.clear()
        MyLogKt.isLogsShown = false
        var evaluated = false
        verbose { evaluated = true; "m" }; debug { evaluated = true; "m" }
        info { evaluated = true; "m" }; warn { evaluated = true; "m" }
        assertFalse(evaluated)
        assertTrue(entries.isEmpty())
    }

    @Test
    fun onlyWhenDebuggableKeepsLogsOffUntilAppIsKnownDebuggable() {
        MyLogKt.onlyWhenDebuggable = true
        assertFalse(MyLogKt.isEnabled)
        logD("hidden")
        var evaluated = false
        logD { evaluated = true; "hidden" }
        assertFalse(evaluated)
        assertTrue(entries.isEmpty())
    }

    @Test
    fun enabledWhenLogsShownAndNotRestricted() {
        assertTrue(MyLogKt.isEnabled)
        MyLogKt.isLogsShown = false
        assertFalse(MyLogKt.isEnabled)
    }
}
