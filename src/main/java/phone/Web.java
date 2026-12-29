package phone;

import com.mojang.blaze3d.textures.GpuTextureView;
import java.lang.reflect.Method;
import java.util.concurrent.CompletableFuture;

/** Talks to MCEF Modern (the in-game Chromium) through reflection. */
final class Web {
    private static CompletableFuture<?> future;
    private static Class<?> api, type;
    private static Object browser;
    private static String pending;
    private static int width, height;
    static String error;

    static void open(String url) {
        pending = url;
        error = null;
        if (future != null) return;
        try {
            api = Class.forName("net.dimaskama.mcef.api.MCEFApi");
            type = Class.forName("net.dimaskama.mcef.api.MCEFBrowser");
            Object init = call(api, null, "initialize");
            Object f;
            try { f = call(api, null, "getInstanceFuture"); }
            catch (NoSuchMethodException e) { f = call(init.getClass(), init, "getInstanceFuture"); }
            future = (CompletableFuture<?>) f;
        } catch (Exception e) { fail(e); }
    }

    static GpuTextureView frame(int w, int h) {
        try {
            if (browser == null) {
                Object mcef = future == null ? null : future.getNow(null);
                if (mcef == null || pending == null) return null;
                browser = call(api, mcef, "createBrowser", pending, false);
                pending = null;
                width = 0;
                for (Method m : type.getMethods()) System.out.println("[pocketphone] " + m);
            } else if (pending != null) {
                call(type, browser, "loadURL", pending);
                pending = null;
            }
            if (w != width || h != height) {
                width = w;
                height = h;
                call(type, browser, "resize", w, h);
                call(type, browser, "setFocus", true);
            }
            return (GpuTextureView) call(type, browser, "getTextureView");
        } catch (Exception e) { fail(e); return null; }
    }

    static void nav(String name) {
        if (browser == null) return;
        try { call(type, browser, name); } catch (Exception e) { fail(e); }
    }

    static void stop() {
        if (browser == null) return;
        try {
            try { call(type, browser, "close"); }
            catch (NoSuchMethodException e) { call(type, browser, "close", true); }
        } catch (Exception e) { fail(e); }
        browser = null;
        pending = null;
    }

    /** Sends mouse or keyboard input to whichever browser method matches the name. */
    static void input(String name, Object event, double... nums) {
        if (browser == null) return;
        for (Method m : type.getMethods()) {
            if (!m.getName().toLowerCase().matches(name)) continue;
            Class<?>[] p = m.getParameterTypes();
            double[] v = nums.clone();
            if (name.contains("wheel") && p.length == 4 && p[3] == double.class) { v[3] = v[2]; v[2] = 0; }
            Object[] args = new Object[p.length];
            int n = 0;
            boolean ok = p.length > 0;
            for (int i = 0; i < p.length && ok; i++) {
                if (event != null && p[i].isInstance(event)) args[i] = event;
                else if (p[i] == boolean.class) args[i] = false;
                else if (n >= v.length) ok = false;
                else if (p[i] == int.class) args[i] = (int) v[n++];
                else if (p[i] == double.class) args[i] = v[n++];
                else if (p[i] == long.class) args[i] = (long) v[n++];
                else if (p[i] == char.class) args[i] = (char) v[n++];
                else ok = false;
            }
            if (!ok) continue;
            try { m.trySetAccessible(); m.invoke(browser, args); } catch (Exception e) { fail(e); }
            return;
        }
    }

    private static Object call(Class<?> c, Object target, String name, Object... args) throws Exception {
        for (Method m : c.getMethods()) {
            if (!m.getName().equals(name) || m.getParameterCount() != args.length) continue;
            m.trySetAccessible();
            try { return m.invoke(target, args); } catch (IllegalArgumentException wrongOverload) { }
        }
        throw new NoSuchMethodException(name);
    }

    private static void fail(Exception e) {
        error = String.valueOf(e.getCause() != null ? e.getCause() : e);
        e.printStackTrace();
    }
}
