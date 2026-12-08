package net.alexandroid.utils.mylog;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.ContextWrapper;
import android.util.Log;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

public class MyLogTest {
    private final List<String> entries = new ArrayList<>();
    private MyLog.Printer originalPrinter;

    @Before
    public void setUp() {
        originalPrinter = MyLog.sPrinter;
        MyLog.sPrinter = new MyLog.Printer() {
            @Override
            public void print(int level, String tag, String message) {
                entries.add(level + "|" + tag + "|" + message);
            }
        };
        MyLog.showLogs(true);
        MyLog.setTag("MyLog");
        MyLog.setIsTimeVisible(false);
        MyLog.setThreadIdVisibility(false);
        MyLog.setPackageNameVisibility(false);
    }

    @After
    public void tearDown() {
        MyLog.sPrinter = originalPrinter;
        MyLog.showLogs(false);
    }

    private static Context contextWithPackage(final String name) {
        return new ContextWrapper(null) {
            @Override
            public String getPackageName() {
                return name;
            }
        };
    }

    @Test
    public void logsAreHiddenWhenDisabled() {
        MyLog.showLogs(false);
        MyLog.d("x");
        MyLog.e("x", new RuntimeException());
        assertTrue(entries.isEmpty());
    }

    @Test
    public void allLevelsAreMapped() {
        MyLog.v("m"); MyLog.d("m"); MyLog.i("m"); MyLog.w("m"); MyLog.e("m"); MyLog.a("m");
        int[] expected = {Log.VERBOSE, Log.DEBUG, Log.INFO, Log.WARN, Log.ERROR, Log.ASSERT};
        assertEquals(expected.length, entries.size());
        for (int i = 0; i < expected.length; i++) {
            assertTrue(entries.get(i), entries.get(i).startsWith(expected[i] + "|MyLog|"));
        }
    }

    @Test
    public void customTagOverloadsAppendTag() {
        MyLog.v("T", "m"); MyLog.d("T", "m"); MyLog.i("T", "m"); MyLog.w("T", "m");
        MyLog.e("T", "m"); MyLog.a("T", "m"); MyLog.e("T", "m", new RuntimeException("r"));
        assertEquals(7, entries.size());
        for (String e : entries) assertTrue(e, e.contains("|MyLog>T|"));
        assertTrue(entries.get(6).contains("Throwable: java.lang.RuntimeException: r"));
    }

    @Test
    public void callerIsTheTestEvenForOverloadsWithThrowable() {
        MyLog.d("m");
        MyLog.e("m", new RuntimeException());
        for (String e : entries) assertTrue(e, e.contains("MyLogTest"));
        assertTrue(entries.get(0), entries.get(0).contains("callerIsTheTestEvenForOverloadsWithThrowable()"));
    }

    @Test
    public void tagHandlingIsConsistentBetweenSetTagAndInit() {
        MyLog.setTag("Abc");
        MyLog.d("m");
        assertTrue(entries.get(0), entries.get(0).contains("|Abc|"));
    }

    @Test
    public void timeAndThreadAreOptional() {
        MyLog.setIsTimeVisible(true);
        MyLog.setThreadIdVisibility(true);
        MyLog.d("m");
        assertTrue(entries.get(0), entries.get(0).matches(".*\\|\\d\\d:\\d\\d:\\d\\d\\.\\d{3} - T:\\d+ +\\| .*"));
    }

    @Test
    public void packageVisibilityWithoutInitDoesNotThrow() {
        MyLog.setPackageNameVisibility(true);
        MyLog.d("m");
        assertEquals(1, entries.size());
        assertTrue(entries.get(0), entries.get(0).contains("MyLogTest"));
    }

    @Test
    public void findCallerSkipsLibraryFramesAndHandlesEmpty() {
        assertNull(MyLog.findCaller(new StackTraceElement[0]));
        StackTraceElement lib = new StackTraceElement(MyLog.class.getName(), "d", "F", 1);
        StackTraceElement app = new StackTraceElement("com.app.Foo", "go", "F", 1);
        assertNull(MyLog.findCaller(new StackTraceElement[]{lib}));
        assertEquals("com.app.Foo", MyLog.findCaller(new StackTraceElement[]{lib, app}).getClassName());
    }

    @Test
    public void buildMessageWorksWithoutCallerAndClassInDefaultPackage() {
        assertEquals("m", MyLog.buildMessage(null, "m", null));
        StackTraceElement noPackage = new StackTraceElement("Foo", "go", "F", 1);
        String out = MyLog.buildMessage(noPackage, "m", null);
        assertTrue(out, out.startsWith("Foo "));
        assertTrue(out, out.endsWith("=> m"));
    }

    @Test
    public void formattingFailureFallsBackToPlainMessage() {
        Throwable broken = new RuntimeException() {
            @Override
            public void printStackTrace(PrintWriter s) {
                throw new IllegalStateException("boom");
            }
        };
        MyLog.e("still logged", broken);
        assertEquals(Log.ERROR + "|MyLog|still logged", entries.get(0));
    }

    @Test
    public void initOverloadsSetPackageTagAndVisibility() {
        MyLog.init(contextWithPackage("com.app"));
        MyLog.setPackageNameVisibility(true);
        MyLog.d("m");
        assertTrue(entries.get(0), entries.get(0).contains("MyLogTest"));

        MyLog.init(contextWithPackage("com.app"), "InitTag");
        MyLog.d("m");
        assertTrue(entries.get(1), entries.get(1).contains("|InitTag|"));

        MyLog.showLogs(false);
        MyLog.init(contextWithPackage("com.app"), "T2", true);
        MyLog.d("m");
        assertTrue(entries.get(2), entries.get(2).contains("|T2|"));
        MyLog.init(contextWithPackage("com.app"), "T3", false);
        MyLog.d("m");
        assertEquals(3, entries.size());
    }

    @Test
    public void packageNameIsRemovedFromClassWhenVisible() {
        MyLog.init(contextWithPackage("net.alexandroid.utils"));
        MyLog.setPackageNameVisibility(true);
        MyLog.d("m");
        assertTrue(entries.get(0), entries.get(0).contains("|.mylog.MyLogTest "));
    }

    @Test
    public void defaultPrinterWritesToAndroidLog() {
        MyLog.sPrinter = originalPrinter;
        MyLog.d("goes to stubbed Log");
        assertEquals(0, entries.size());
    }
}
