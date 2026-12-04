/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  android.app.Activity
 *  android.content.res.AssetManager
 *  android.util.Log
 */
package org.libreoffice.kit;

import android.app.Activity;
import android.content.res.AssetManager;
import android.util.Log;
import java.nio.ByteBuffer;
import org.libreoffice.kit.NativeLibLoader;

public final class LibreOfficeKit {
    private static String LOGTAG = "LibreOfficeKit";
    static boolean initializeDone = false;
    private static AssetManager mgr;

    static {
        NativeLibLoader.load();
    }

    private LibreOfficeKit() {
    }

    public static native ByteBuffer getLibreOfficeKitHandle();

    /*
     * Enabled aggressive block sorting
     * Enabled unnecessary exception pruning
     * Enabled aggressive exception aggregation
     */
    public static void init(Activity activity) {
        synchronized (LibreOfficeKit.class) {
            boolean bl = initializeDone;
            if (bl) {
                return;
            }
            mgr = activity.getResources().getAssets();
            String string = activity.getApplicationInfo().dataDir;
            Log.i((String)LOGTAG, (String)String.format("Initializing LibreOfficeKit, dataDir=%s\n", string));
            LibreOfficeKit.redirectStdio(true);
            if (!LibreOfficeKit.initializeNative(string, activity.getApplication().getCacheDir().getAbsolutePath(), activity.getApplication().getPackageResourcePath(), mgr)) {
                Log.e((String)LOGTAG, (String)"Initialize native failed!");
                return;
            }
            initializeDone = true;
            return;
        }
    }

    public static void initializeLibrary() {
    }

    private static native boolean initializeNative(String var0, String var1, String var2, AssetManager var3);

    public static native void putenv(String var0);

    public static native void redirectStdio(boolean var0);
}
