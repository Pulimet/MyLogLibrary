package net.alexandroid.utils.mylogsmaple.some.place

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import net.alexandroid.utils.mylogkt.*
import net.alexandroid.utils.mylogsmaple.BuildConfig
import net.alexandroid.utils.mylogsmaple.databinding.ActivityKotlinBinding
import kotlin.concurrent.thread

class KotlinActivity : AppCompatActivity() {

    private lateinit var binding: ActivityKotlinBinding
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityKotlinBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        binding.fab.setOnClickListener { log() }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun log() {
        justPrintLogs()
        customTag()
        showPackageName()
        hideTime()
        showThreadId()
        printExceptionLog()
        changeTag()
        aFunctionWithVeryLongName()
        space()
        lazyMessage()
    }

    private fun lazyMessage() {
        logD { "Lazy message, built only when logs are enabled" }
        logD("===============================================================")
    }

    private fun space() {
        logD("Spacing enabled")
        MyLogKt.isSpacingEnabled = false
        logD("Spacing disabled")

        MyLogKt.isSpacingEnabled = true
    }

    private fun aFunctionWithVeryLongName() {
        logD("Wrapping enabled by default")
        MyLogKt.isLengthShouldWrap = false
        logD("Wrapping disabled")

        MyLogKt.isLengthShouldWrap = true
    }

    private fun changeTag() {
        logD("Log with default tag")
        MyLogKt.tag = "CustomDefaultTag"
        logD("Changed default tag")
        MyLogKt.tag = "MyLog"
    }

    private fun printExceptionLog() {
        logE("Show Exception", t = NullPointerException())
        logD("===============================================================")
    }

    private fun customTag() {
        logD("Without custom tag")
        logD("Custom tag example 1", "CustomTag1")
        logD("Custom tag example 2", "CustomTag2")
    }

    private fun showThreadId() {
        logW("Show thread name disabled")
        MyLogKt.isThreadNameVisible = true
        logW("Show thread name enabled")
        thread { logD("Other thread") }
        handler.postDelayed({
            logD("===============================================================")
            MyLogKt.isThreadNameVisible = false
        }, 500)
    }

    private fun hideTime() {
        logD("Default time format")
        MyLogKt.timeFormat = "HH:mm"
        logD("Time format changed")
        MyLogKt.isTimeVisible = false
        logW("Show time disabled")
        logD("===============================================================")
        MyLogKt.timeFormat = "HH:mm:ss.SSS"
        MyLogKt.isTimeVisible = BuildConfig.isTimeVisible
    }

    private fun showPackageName() {
        logW("Show package disabled")
        MyLogKt.packageName = packageName
        MyLogKt.isPackageNameVisible = true
        logW("Show package enabled")
        logD("Some log for tests")
        MyLogKt.isPackageNameVisible = false
        logD("===============================================================")
    }

    private fun justPrintLogs() {
        logD()
        logD("Empty 1")
        logI("Empty 2")
        logW("Empty 3")
        logE("Empty 4")
        logD("===============================================================")
    }
}
