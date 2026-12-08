package net.alexandroid.utils.mylogsmaple;

import android.app.Application;

import net.alexandroid.utils.mylog.MyLog;
import net.alexandroid.utils.mylogkt.MyLogKt;

import static net.alexandroid.utils.mylogkt.MyLogKtKt.logD;

public class MyApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // Java version
        MyLog.init(this, "MyLog", BuildConfig.DEBUG);
        MyLog.d("init");

        // Kotlin version
        MyLogKt kt = MyLogKt.INSTANCE;
        kt.setLogsShown(BuildConfig.DEBUG);
        kt.setTag("MyLog");
        kt.setThreadNameVisible(BuildConfig.isThreadNameVisible);
        kt.setTimeVisible(BuildConfig.isTimeVisible);
        kt.setPackageNameVisible(BuildConfig.isPackageNameVisible);
        kt.setClassNameVisible(BuildConfig.isClassNameVisible);
        kt.setMethodNameVisible(BuildConfig.isMethodNameVisible);
        kt.setSpacingEnabled(BuildConfig.isSpacingEnabled);
        kt.setLengthShouldWrap(BuildConfig.isLengthShouldWrap);
        kt.setClassNameLength(BuildConfig.classNameLength);
        kt.setMethodNameLength(BuildConfig.methodNameLength);
        logD("init");
    }
}
