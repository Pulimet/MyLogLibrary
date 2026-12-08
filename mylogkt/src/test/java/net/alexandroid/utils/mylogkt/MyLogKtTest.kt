package net.alexandroid.utils.mylogkt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MyLogKtTest {

    private val lib = "net.alexandroid.utils.mylogkt.MyLogKt"
    private val libFile = "net.alexandroid.utils.mylogkt.MyLogKtKt"

    @Before
    fun resetConfig() {
        MyLogKt.isTimeVisible = false
        MyLogKt.isThreadNameVisible = false
        MyLogKt.isPackageNameVisible = false
        MyLogKt.isClassNameVisible = true
        MyLogKt.isMethodNameVisible = true
        MyLogKt.isSpacingEnabled = true
        MyLogKt.isLengthShouldWrap = true
        MyLogKt.classNameLength = 15
        MyLogKt.methodNameLength = 15
        MyLogKt.threadNameLength = 6
        MyLogKt.packageName = ""
    }

    private fun frame(cls: String, method: String = "run") = StackTraceElement(cls, method, "F.kt", 1)

    @Test
    fun logsAreOffByDefault() {
        assertEquals(false, MyLogKt.isLogsShown)
    }

    @Test
    fun findCaller_handlesEmptyAndLibraryOnlyStacks() {
        assertNull(MyLogKt.findCaller(null))
        assertNull(MyLogKt.findCaller(emptyArray()))
        assertNull(MyLogKt.findCaller(arrayOf(frame(lib), frame(libFile))))
    }

    @Test
    fun findCaller_skipsOnlyExactLibraryClasses() {
        val stack = arrayOf(frame(lib), frame(libFile), frame("com.app.MyLogKtHelper", "go"))
        assertEquals("com.app.MyLogKtHelper", MyLogKt.findCaller(stack)?.className)
    }

    @Test
    fun buildMessage_formatsClassMethodAndMessage() {
        val out = MyLogKt.buildMessage(frame("com.app.Foo", "bar"), "hi", null, 0L, "main")
        assertEquals("Foo             # bar()            => hi", out)
    }

    @Test
    fun buildMessage_wrapsLongNamesAndSkipsSpacingWhenDisabled() {
        MyLogKt.isSpacingEnabled = false
        MyLogKt.classNameLength = 3
        MyLogKt.methodNameLength = 2
        val out = MyLogKt.buildMessage(frame("com.app.Foobar", "bazqux"), "", null, 0L, "main")
        assertEquals("Foo # ba()", out)
    }

    @Test
    fun buildMessage_worksWithoutCallerAndAppendsThrowable() {
        val out = MyLogKt.buildMessage(null, "boom", IllegalStateException("x"), 0L, "main")
        assertTrue(out.startsWith("=> boom\n Throwable: java.lang.IllegalStateException: x"))
    }

    @Test
    fun buildMessage_padsThreadName() {
        MyLogKt.isThreadNameVisible = true
        MyLogKt.isClassNameVisible = false
        MyLogKt.isMethodNameVisible = false
        assertEquals("T:ab     | => m", MyLogKt.buildMessage(null, "m", null, 0L, "ab"))
    }
}
