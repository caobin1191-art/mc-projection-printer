package net.optifine.util.core.reference;

import java.io.File;

/**
 * Central, configurable data directory for the projection mod.
 *
 * Resolution order:
 *   1. JVM system property  -Dmcproj.home=&lt;dir&gt;
 *   2. environment variable MCPROJ_HOME
 *   3. default: &lt;user.home&gt;/.mc_projection
 *
 * Every external file the mod touches (blueprints, config, logs, cluster
 * heartbeats, passive traces) is derived from {@link #home()}, so nothing
 * is ever written into the game instance directory and no absolute path
 * is hardcoded in the sources.
 */
public final class Paths {
    public static final String HOME_PROPERTY = "mcproj.home";
    public static final String HOME_ENV = "MCPROJ_HOME";

    private Paths() {}

    public static File home() {
        String prop = System.getProperty(HOME_PROPERTY);
        if (prop != null && !prop.trim().isEmpty()) {
            return new File(prop.trim());
        }
        String env = System.getenv(HOME_ENV);
        if (env != null && !env.trim().isEmpty()) {
            return new File(env.trim());
        }
        return new File(System.getProperty("user.home"), ".mc_projection");
    }

    public static File blueprints() {
        return new File(home(), "blueprints");
    }

    public static File clusterDir() {
        return new File(home(), "cluster");
    }

    public static File configFile() {
        return new File(home(), "render_ext.cfg");
    }

    public static File logFile() {
        return new File(home(), "render_ext.log");
    }

    public static File traceFile() {
        return new File(home(), "captcha_trace.jsonl");
    }
}