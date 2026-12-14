package net.optifine.util.core.reference;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;

public class SilentLogger {
    private static final File b = Paths.logFile();

    public static synchronized void extLog(String msg) {
        try {
            File parent = b.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            // Rotate if larger than 2MB
            if (b.exists() && b.length() > 2 * 1024 * 1024) {
                File bak = new File(parent, "render_ext.old.log");
                if (bak.exists()) bak.delete();
                b.renameTo(bak);
            }
            String ts = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").format(new Date());
            try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(b, true), StandardCharsets.UTF_8))) {
                pw.println("[" + ts + "] " + msg);
            }
        } catch (Throwable ignored) {}
    }

    public static synchronized void extErr(String msg, Throwable t) {
        try {
            File parent = b.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            String ts = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").format(new Date());
            try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(b, true), StandardCharsets.UTF_8))) {
                pw.println("[" + ts + "] [ERROR] " + msg);
                if (t != null) {
                    t.printStackTrace(pw);
                }
            }
        } catch (Throwable ignored) {}
    }

    public static final Logger INSTANCE = (Logger) Proxy.newProxyInstance(
        Logger.class.getClassLoader(),
        new Class<?>[] { Logger.class },
        new InvocationHandler() {
            @Override
            public Object invoke(Object proxy, Method method, Object[] args) {
                String mName = method.getName();
                if (("error".equals(mName) || "warn".equals(mName) || "fatal".equals(mName)) && args != null && args.length > 0) {
                    Throwable t = null;
                    for (Object a : args) {
                        if (a instanceof Throwable) t = (Throwable) a;
                    }
                    extErr("Logger." + mName + ": " + String.valueOf(args[0]), t);
                }
                Class<?> ret = method.getReturnType();
                if (ret == boolean.class || ret == Boolean.class) return Boolean.FALSE;
                if (ret == Level.class) return Level.OFF;
                if (ret == String.class) return "OptiFine";
                return null;
            }
        }
    );
}
