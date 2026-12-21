package com.deflight.bm;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Button Mapper (NEMESIS version) inside the car's Android Auto app,
 * com.google.android.projection.sink: the HMG-API version's hooks (hooks/AndroidAuto.java)
 * as a LivePatch. The patch adds calls to:
 *   GalReceiver.registerKeyCodes(int[])  -> keys(list): adds Home, Back and Play/Pause
 *   InputSource.translateKeycode(int)    -> translate(code) at its return: the Play/Pause mark to 85
 *   GalReceiverService.onConnected       -> connected(service): keep it, listen for AA_KEY, PHONE
 *   GalReceiverService.onDisconnected(int, boolean, int) -> PHONE to the app
 * (GalReceiverService.onCreate is left alone: other packages change it, issue #4.)
 * AA_KEY (extras key, code, delay; only from an app holding
 * com.deflight.buttonmapper.permission.OPEN): that key down, then up 100 ms later, the way the
 * car sends its own (GalConnectionManager.sessionSendKeyDownEvent / UpEvent).
 */
public final class Aa {
    private Aa() {}

    static final String TAG = "ButtonMapper";
    static final String KEY = "com.deflight.buttonmapper.AA_KEY";
    static final String PERMISSION = "com.deflight.buttonmapper.permission.OPEN";
    static final int PLAY_PAUSE = 85, PLAY_PAUSE_MARK = 0x20000000 + PLAY_PAUSE;
    static final int[] ADDED = { 3, 4, PLAY_PAUSE_MARK };

    static volatile Object service;
    static boolean registered;

    public static int[] keys(int[] stock) {
        if (stock == null) return null;
        int[] all = new int[stock.length + ADDED.length];
        System.arraycopy(stock, 0, all, 0, stock.length);
        System.arraycopy(ADDED, 0, all, stock.length, ADDED.length);
        Log.i(TAG, "Android Auto keys: Home, Back and Play/Pause added to the car's " + stock.length);
        return all;
    }

    public static int translate(int code) {
        return code == PLAY_PAUSE_MARK ? PLAY_PAUSE : code;
    }

    static void created(Object s) {
        try {
            service = s;
            Context c = ((Context) s).getApplicationContext();
            synchronized (Aa.class) {
                if (registered) return;
                registered = true;
            }
            c.registerReceiver(new BroadcastReceiver() {
                @Override public void onReceive(Context x, Intent i) {
                    int code = i.getIntExtra("code", 0);
                    final String key = i.getStringExtra("key");
                    if (code == PLAY_PAUSE) code = PLAY_PAUSE_MARK;
                    final int send = code;
                    new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                        @Override public void run() { send(key, send); }
                    }, i.getLongExtra("delay", 0));
                }
            }, new IntentFilter(KEY), PERMISSION, null);
            Log.i(TAG, "Android Auto app: Button Mapper ready");
        } catch (Throwable t) {
            Log.e(TAG, "Android Auto app: Button Mapper not ready", t);
        }
    }

    public static void connected(Object s) {
        created(s);
        tell((Context) s, true);
    }

    public static void disconnected(Object s) { tell((Context) s, false); }

    static void tell(Context c, boolean on) {
        try {
            c.sendBroadcast(new Intent("com.deflight.buttonmapper.PHONE").setPackage("com.deflight.buttonmapper")
                    .addFlags(0x20 /* FLAG_INCLUDE_STOPPED_PACKAGES */).putExtra("on", on).putExtra("aa", true));
            Log.i(TAG, "Android Auto " + (on ? "connected" : "not connected") + ": told Button Mapper");
        } catch (Throwable t) {
            Log.e(TAG, "Android Auto connection", t);
        }
    }

    static void send(final String key, final int code) {
        Object s = service;
        if (s == null || code == 0) { Log.i(TAG, key + ": Android Auto isn't running"); return; }
        try {
            Field f = s.getClass().getDeclaredField("mConnectionManager");
            f.setAccessible(true);
            final Object cm = f.get(s);
            if (cm == null) { Log.i(TAG, key + ": no Android Auto connection"); return; }
            Method down = cm.getClass().getMethod("sessionSendKeyDownEvent", int.class);
            final Method up = cm.getClass().getMethod("sessionSendKeyUpEvent", int.class);
            down.invoke(cm, code);
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override public void run() {
                    try { up.invoke(cm, code); } catch (Throwable t) { Log.e(TAG, key + ": Android Auto key up", t); }
                }
            }, 100);
            Log.i(TAG, key + " -> Android Auto key " + code);
        } catch (Throwable t) {
            Log.e(TAG, key + ": Android Auto key " + code + " failed", t);
        }
    }
}
