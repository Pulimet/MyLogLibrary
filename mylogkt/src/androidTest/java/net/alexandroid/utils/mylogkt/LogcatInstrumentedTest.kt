package net.alexandroid.utils.mylogkt

import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Verifies on a real device that the default printer reaches Logcat. */
class LogcatInstrumentedTest {
    @Before
    fun setUp() {
        MyLogKt.configure { LogConfig(tag = "MyLogKtIT", isLogsShown = true) }
    }

    @After
    fun tearDown() {
        MyLogKt.configure { LogConfig() }
    }

    private fun readLogcat(): String {
        val process = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-s", "MyLogKtIT", "MyLogKtIT>Custom"))
        return process.inputStream.bufferedReader().readText()
    }

    @Test
    fun logsReachLogcatWithCallerAndMessage() {
        logI("instrumented hello")
        logE("instrumented custom", "Custom", IllegalStateException("kaboom"))

        val output = readLogcat()
        assertTrue(output, output.contains("I MyLogKtIT"))
        assertTrue(output, output.contains("LogcatInstrume… # logsReachLogca…()"))
        assertTrue(output, output.contains("=> instrumented hello"))
        assertTrue(output, output.contains("MyLogKtIT>Custom"))
        assertTrue(output, output.contains("java.lang.IllegalStateException: kaboom"))
    }

    @Test
    fun disabledLogsNeverReachLogcat() {
        MyLogKt.isLogsShown = false
        logW("should-not-appear-xyz")
        assertTrue(!readLogcat().contains("should-not-appear-xyz"))
    }
}
