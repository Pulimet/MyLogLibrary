package net.alexandroid.utils.mylogkt

import android.util.Log
import net.alexandroid.utils.mylogkt.MyLogKt.logIt
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MyLogKt {
    private const val OBJECT_CLASS = "net.alexandroid.utils.mylogkt.MyLogKt"
    private const val FILE_CLASS = "net.alexandroid.utils.mylogkt.MyLogKtKt"

    @Volatile var tag: String = "MyLog"

    @Volatile var packageName = ""

    // Logs are off by default so release builds never leak data unless explicitly enabled
    @Volatile var isLogsShown = false
    @Volatile var isThreadNameVisible = false
    @Volatile var isTimeVisible = true
    @Volatile var isPackageNameVisible = false
    @Volatile var isClassNameVisible = true
    @Volatile var isMethodNameVisible = true
    @Volatile var isSpacingEnabled = true
    @Volatile var isLengthShouldWrap = true

    @Volatile var classNameLength = 15
    @Volatile var packageAndClassNameLength = 35
    @Volatile var methodNameLength = 15
    @Volatile var threadNameLength = 6
    @Volatile var timeFormat = "HH:mm:ss.SSS"

    private class CachedFormat(val pattern: String, val format: SimpleDateFormat)

    private val timeFormatter = ThreadLocal<CachedFormat?>()

    internal fun logIt(level: Int, msg: String, t: Throwable?, customTag: String?) {
        if (!isLogsShown) return

        val fullTag = if (customTag == null) tag else "$tag>$customTag"
        val text = try {
            val needsCaller = isClassNameVisible || isMethodNameVisible
            val caller = if (needsCaller) findCaller(Throwable().stackTrace) else null
            buildMessage(caller, msg, t, System.currentTimeMillis(), Thread.currentThread().name)
        } catch (e: Exception) {
            msg
        }

        Log.println(level, fullTag, text)
    }

    internal fun findCaller(stackTrace: Array<StackTraceElement>?): StackTraceElement? {
        if (stackTrace == null) return null
        return stackTrace.firstOrNull { it.className != OBJECT_CLASS && it.className != FILE_CLASS }
    }

    internal fun buildMessage(
        element: StackTraceElement?,
        msg: String,
        t: Throwable?,
        nowMillis: Long,
        threadName: String
    ): String {
        val result = StringBuilder()

        if (isTimeVisible) result.append(getTime(nowMillis)).append(" - ")
        if (isThreadNameVisible) result.append("T:").append(formatThreadName(threadName)).append(" | ")
        if (element != null) {
            if (isClassNameVisible) addClassName(element, result)
            if (isMethodNameVisible) addMethodName(element, result)
        }

        addMessage(msg, result)
        addExceptionIfNotNull(t, result)
        return result.toString()
    }

    private fun formatThreadName(name: String): String {
        val result = StringBuilder(name)
        addSpaces(result, threadNameLength - name.length)
        return result.toString()
    }

    private fun addClassName(element: StackTraceElement, result: StringBuilder) {
        val fullClassName = element.className
        val maxLength = if (isPackageNameVisible) packageAndClassNameLength else classNameLength

        var classNameFormatted = if (isPackageNameVisible) {
            fullClassName.replace(packageName, "")
        } else {
            fullClassName.substring(fullClassName.lastIndexOf('.') + 1)
        }

        if (isLengthShouldWrap) classNameFormatted = wrapString(classNameFormatted, maxLength)
        result.append(classNameFormatted)

        addSpaces(result, maxLength - classNameFormatted.length)
        result.append(" # ")
    }

    private fun addMethodName(element: StackTraceElement, result: StringBuilder) {
        var methodName = element.methodName
        if (isLengthShouldWrap) methodName = wrapString(methodName, methodNameLength)
        result.append(methodName).append("()")
        addSpaces(result, methodNameLength - methodName.length)
    }

    private fun addMessage(msg: String, result: StringBuilder) {
        if (msg.isNotEmpty()) {
            result.append("=> ")
            result.append(msg)
        }
    }

    private fun addExceptionIfNotNull(t: Throwable?, result: StringBuilder) {
        if (t != null) {
            result.append("\n Throwable: ")
            val sw = StringWriter()
            val pw = PrintWriter(sw)
            t.printStackTrace(pw)
            pw.flush()
            result.append(sw.toString())
        }
    }

    private fun wrapString(string: String, maxLength: Int): String {
        return string.substring(0, string.length.coerceAtMost(maxLength))
    }

    private fun addSpaces(result: StringBuilder, spaces: Int) {
        if (!isSpacingEnabled) return
        for (i in 0 until spaces) result.append(' ')
    }

    private fun getTime(nowMillis: Long): String {
        val pattern = timeFormat
        var cached = timeFormatter.get()
        if (cached == null || cached.pattern != pattern) {
            cached = CachedFormat(pattern, SimpleDateFormat(pattern, Locale.getDefault()))
            timeFormatter.set(cached)
        }
        return cached.format.format(Date(nowMillis))
    }
}

@JvmOverloads
fun logV(msg: String = "", customTag: String? = null, t: Throwable? = null) =
    logIt(Log.VERBOSE, msg, t, customTag)

@JvmOverloads
fun logD(msg: String = "", customTag: String? = null, t: Throwable? = null) =
    logIt(Log.DEBUG, msg, t, customTag)

@JvmOverloads
fun logI(msg: String = "", customTag: String? = null, t: Throwable? = null) =
    logIt(Log.INFO, msg, t, customTag)

@JvmOverloads
fun logW(msg: String = "", customTag: String? = null, t: Throwable? = null) =
    logIt(Log.WARN, msg, t, customTag)

@JvmOverloads
fun logE(msg: String = "", customTag: String? = null, t: Throwable? = null) =
    logIt(Log.ERROR, msg, t, customTag)

@JvmOverloads
fun logA(msg: String = "", customTag: String? = null, t: Throwable? = null) =
    logIt(Log.ASSERT, msg, t, customTag)

// Same functions with different names (excluding assert).
// There is intentionally no "error" alias: it would shadow kotlin.error() for files that star-import this package.
@JvmOverloads
fun verbose(msg: String = "", customTag: String? = null, t: Throwable? = null) =
    logIt(Log.VERBOSE, msg, t, customTag)

@JvmOverloads
fun debug(msg: String = "", customTag: String? = null, t: Throwable? = null) =
    logIt(Log.DEBUG, msg, t, customTag)

@JvmOverloads
fun info(msg: String = "", customTag: String? = null, t: Throwable? = null) =
    logIt(Log.INFO, msg, t, customTag)

@JvmOverloads
fun warn(msg: String = "", customTag: String? = null, t: Throwable? = null) =
    logIt(Log.WARN, msg, t, customTag)

// Lazy variants: the message is only built when logging is enabled
fun logV(customTag: String? = null, t: Throwable? = null, msg: () -> String) =
    if (MyLogKt.isLogsShown) logIt(Log.VERBOSE, msg(), t, customTag) else Unit

fun logD(customTag: String? = null, t: Throwable? = null, msg: () -> String) =
    if (MyLogKt.isLogsShown) logIt(Log.DEBUG, msg(), t, customTag) else Unit

fun logI(customTag: String? = null, t: Throwable? = null, msg: () -> String) =
    if (MyLogKt.isLogsShown) logIt(Log.INFO, msg(), t, customTag) else Unit

fun logW(customTag: String? = null, t: Throwable? = null, msg: () -> String) =
    if (MyLogKt.isLogsShown) logIt(Log.WARN, msg(), t, customTag) else Unit

fun logE(customTag: String? = null, t: Throwable? = null, msg: () -> String) =
    if (MyLogKt.isLogsShown) logIt(Log.ERROR, msg(), t, customTag) else Unit
