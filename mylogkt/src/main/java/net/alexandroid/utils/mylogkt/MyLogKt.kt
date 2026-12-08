package net.alexandroid.utils.mylogkt

import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.Log
import net.alexandroid.utils.mylogkt.MyLogKt.logIt

object MyLogKt {
    @Volatile
    var config = LogConfig()
        private set

    /**
     * Output sink. Anything set here receives every formatted message, so only assign
     * trusted code and never forward logs to untrusted destinations.
     */
    @Volatile
    var printer = LogPrinter { level, tag, message ->
        // Long messages (for example stack traces) would be cut by Logcat, so print them in pieces
        LogFormatter.chunk(message).forEach { Log.println(level, tag, it) }
    }

    @Volatile
    private var isDebuggable = false

    /**
     * Optional. Lets [LogConfig.onlyWhenDebuggable] know whether the app is debuggable.
     * Without it, `onlyWhenDebuggable = true` keeps logs disabled.
     */
    fun init(context: Context) {
        isDebuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    }

    /** True when a log call would currently print. Used by the lazy overloads. */
    val isEnabled: Boolean
        get() = isEnabled(config)

    private fun isEnabled(cfg: LogConfig) = cfg.isLogsShown && (!cfg.onlyWhenDebuggable || isDebuggable)

    @Volatile
    internal var clock: () -> Long = System::currentTimeMillis

    /** Atomically replaces the settings, e.g. `MyLogKt.configure { copy(isLogsShown = true) }`. */
    @Synchronized
    fun configure(transform: LogConfig.() -> LogConfig) {
        config = config.transform()
    }

    var tag: String
        get() = config.tag
        set(value) = configure { copy(tag = value) }
    var customTagMode: CustomTagMode
        get() = config.customTagMode
        set(value) = configure { copy(customTagMode = value) }
    var packageName: String
        get() = config.packageName
        set(value) = configure { copy(packageName = value) }
    var isLogsShown: Boolean
        get() = config.isLogsShown
        set(value) = configure { copy(isLogsShown = value) }
    var onlyWhenDebuggable: Boolean
        get() = config.onlyWhenDebuggable
        set(value) = configure { copy(onlyWhenDebuggable = value) }
    var isThreadNameVisible: Boolean
        get() = config.isThreadNameVisible
        set(value) = configure { copy(isThreadNameVisible = value) }
    var isTimeVisible: Boolean
        get() = config.isTimeVisible
        set(value) = configure { copy(isTimeVisible = value) }
    var isPackageNameVisible: Boolean
        get() = config.isPackageNameVisible
        set(value) = configure { copy(isPackageNameVisible = value) }
    var isClassNameVisible: Boolean
        get() = config.isClassNameVisible
        set(value) = configure { copy(isClassNameVisible = value) }
    var isMethodNameVisible: Boolean
        get() = config.isMethodNameVisible
        set(value) = configure { copy(isMethodNameVisible = value) }
    var isSpacingEnabled: Boolean
        get() = config.isSpacingEnabled
        set(value) = configure { copy(isSpacingEnabled = value) }
    var isLengthShouldWrap: Boolean
        get() = config.isLengthShouldWrap
        set(value) = configure { copy(isLengthShouldWrap = value) }
    var truncationMarker: String
        get() = config.truncationMarker
        set(value) = configure { copy(truncationMarker = value) }
    var classNameLength: Int
        get() = config.classNameLength
        set(value) = configure { copy(classNameLength = value) }
    var packageAndClassNameLength: Int
        get() = config.packageAndClassNameLength
        set(value) = configure { copy(packageAndClassNameLength = value) }
    var methodNameLength: Int
        get() = config.methodNameLength
        set(value) = configure { copy(methodNameLength = value) }
    var threadNameLength: Int
        get() = config.threadNameLength
        set(value) = configure { copy(threadNameLength = value) }
    var timeFormat: String
        get() = config.timeFormat
        set(value) = configure { copy(timeFormat = value) }

    internal fun logIt(level: Int, msg: String, t: Throwable?, customTag: String?) {
        val cfg = config
        if (!isEnabled(cfg)) return

        val tag = LogFormatter.resolveTag(cfg, customTag)
        val text = try {
            val needsCaller = cfg.isClassNameVisible || cfg.isMethodNameVisible
            val caller = if (needsCaller) LogFormatter.findCaller(Throwable().stackTrace) else null
            LogFormatter.format(cfg, caller, msg, t, clock(), Thread.currentThread().name)
        } catch (e: Exception) {
            msg
        }

        printer.print(level, tag, text)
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

// Lazy variants: the message lambda is only invoked when logging is enabled
inline fun verbose(customTag: String? = null, t: Throwable? = null, msg: () -> String) = logV(customTag, t, msg)

inline fun debug(customTag: String? = null, t: Throwable? = null, msg: () -> String) = logD(customTag, t, msg)

inline fun info(customTag: String? = null, t: Throwable? = null, msg: () -> String) = logI(customTag, t, msg)

inline fun warn(customTag: String? = null, t: Throwable? = null, msg: () -> String) = logW(customTag, t, msg)

inline fun logV(customTag: String? = null, t: Throwable? = null, msg: () -> String) {
    if (MyLogKt.isEnabled) logV(msg(), customTag, t)
}

inline fun logD(customTag: String? = null, t: Throwable? = null, msg: () -> String) {
    if (MyLogKt.isEnabled) logD(msg(), customTag, t)
}

inline fun logI(customTag: String? = null, t: Throwable? = null, msg: () -> String) {
    if (MyLogKt.isEnabled) logI(msg(), customTag, t)
}

inline fun logW(customTag: String? = null, t: Throwable? = null, msg: () -> String) {
    if (MyLogKt.isEnabled) logW(msg(), customTag, t)
}

inline fun logE(customTag: String? = null, t: Throwable? = null, msg: () -> String) {
    if (MyLogKt.isEnabled) logE(msg(), customTag, t)
}

inline fun logA(customTag: String? = null, t: Throwable? = null, msg: () -> String) {
    if (MyLogKt.isEnabled) logA(msg(), customTag, t)
}
