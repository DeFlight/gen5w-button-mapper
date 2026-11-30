package com.deflight.bm;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import java.lang.reflect.Method;

/**
 * Button Mapper (NEMESIS version) inside the car's CarPlay app, com.daudio.app.dipo: the
 * HMG-API version's hooks (hooks/Entry.java) as a LivePatch. The patch adds calls to:
 *   CarPlayService.onCreate          -> created(service): keep it, listen for REQUEST_UI
 *   CarPlayService.createCarPlay     sets its Home and Back arguments true and its playback
 *                                    config to PlayOrPause (no call here)
 *   CarPlayService.onSessionStarted / onSessionFinalized / onSessionFailed
 *                                    -> session(service, on): PHONE to the app
 * REQUEST_UI (extras key, target, delay; only from an app holding
 * com.deflight.buttonmapper.permission.OPEN): a URL goes to requestUI(String), "#C:<name>"
 * presses that CarPlay button, "#Siri" starts Siri.
 */
public final class Dipo {
    private Dipo() {}

    static final String TAG = "ButtonMapper";
    static final String ACTION = "com.deflight.buttonmapper.REQUEST_UI";
    static final String PERMISSION = "com.deflight.buttonmapper.permission.OPEN";
    static final String REMOTE = "android.intent.action.REMOTE_CARPLAY_SERVICE";
    static final String BUTTON = "#C:", SIRI = "#Siri";

    static volatile Object service;
    static volatile Method requestUI;
    static volatile Object remote;
    static boolean registered;

    public static void created(Object s) {
        try {
            service = s;
            requestUI = s.getClass().getMethod("requestUI", String.class);
            final Context c = ((Context) s).getApplicationContext();
            synchronized (Dipo.class) {
                if (!registered) {
                    registered = true;
                    c.registerReceiver(new BroadcastReceiver() {
                        @Override public void onReceive(Context x, Intent i) {
                            final String key = i.getStringExtra("key"), url = i.getStringExtra("target");
                            if (url == null) return;
                            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                                @Override public void run() { request(key, url); }
                            }, i.getLongExtra("delay", 0));
                        }
                    }, new IntentFilter(ACTION), PERMISSION, null);
                    // the remote media interface the car's own next/previous keys use (DipoService)
                    c.bindService(new Intent(REMOTE).setPackage(c.getPackageName()), new ServiceConnection() {
                        @Override public void onServiceConnected(ComponentName n, IBinder b) { remote = b; }
                        @Override public void onServiceDisconnected(ComponentName n) { remote = null; }
                    }, Context.BIND_AUTO_CREATE);
                }
            }
            Log.i(TAG, "CarPlay app: Button Mapper ready");
        } catch (Throwable t) {
            Log.e(TAG, "CarPlay app: Button Mapper not ready", t);
        }
    }

    public static void session(Object s, boolean on) {
        try {
            ((Context) s).sendBroadcast(new Intent("com.deflight.buttonmapper.PHONE").setPackage("com.deflight.buttonmapper")
                    .addFlags(0x20 /* FLAG_INCLUDE_STOPPED_PACKAGES */).putExtra("on", on));
            Log.i(TAG, "CarPlay session " + (on ? "started" : "ended") + ": told Button Mapper");
        } catch (Throwable t) {
            Log.e(TAG, "CarPlay session", t);
        }
    }

    public static void sessionOn(Object s) { session(s, true); }

    public static void sessionOff(Object s) { session(s, false); }

    static void request(String key, String url) {
        Object s = service;
        if (s == null || requestUI == null) { Log.i(TAG, key + ": CarPlay isn't running"); return; }
        if (url.startsWith(BUTTON)) {
            String name = url.substring(BUTTON.length());
            if (mediaCommand(key, name)) return;
            button(key, s, name);
            return;
        }
        if (SIRI.equals(url)) { siri(key, s); return; }
        try {
            requestUI.invoke(s, url);
            Log.i(TAG, key + " -> requestUI(\"" + url + "\")");
        } catch (Throwable t) {
            Log.e(TAG, key + ": requestUI failed", t);
        }
    }

    /** a CarPlay button: onConsumer(button, true), then false 100 ms later */
    static void button(final String key, final Object s, final String name) {
        try {
            Class<?> cc = Class.forName("com.daudio.app.dipo.telechips.CarPlayConsumer", false, s.getClass().getClassLoader());
            final Object b = cc.getField(name).get(null);
            final Method on = s.getClass().getMethod("onConsumer", cc, boolean.class);
            on.invoke(s, b, true);
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override public void run() {
                    try { on.invoke(s, b, false); } catch (Throwable t) { Log.e(TAG, key + ": " + name + " up", t); }
                }
            }, 100);
            Log.i(TAG, key + " -> CarPlay " + name);
        } catch (Throwable t) {
            Log.e(TAG, key + ": CarPlay " + name + " failed", t);
        }
    }

    /** next (1) and previous (2) the way the car's own keys send them: the remote media interface's sendCommand */
    static boolean mediaCommand(String key, String name) {
        int cmd = "ScanNextTrack".equals(name) ? 1 : "ScanPreviousTrack".equals(name) ? 2 : 0;
        Object r = remote;
        if (cmd == 0 || r == null) return false;
        try {
            r.getClass().getMethod("sendCommand", int.class, int.class).invoke(r, cmd, 0);
            Log.i(TAG, key + " -> CarPlay media command " + cmd);
            return true;
        } catch (Throwable t) {
            Log.e(TAG, key + ": media command " + cmd + " failed, pressing " + name, t);
            return false;
        }
    }

    /** Siri as the car's voice key does it: requestSiriAction(ButtonDown), then ButtonUp */
    static void siri(final String key, final Object s) {
        try {
            Class<?> sa = Class.forName("com.daudio.app.dipo.telechips.CarPlaySiriAction", false, s.getClass().getClassLoader());
            final Method req = s.getClass().getMethod("requestSiriAction", sa);
            final Object down = sa.getField("ButtonDown").get(null), up = sa.getField("ButtonUp").get(null);
            req.invoke(s, down);
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override public void run() {
                    try { req.invoke(s, up); } catch (Throwable t) { Log.e(TAG, key + ": Siri up", t); }
                }
            }, 100);
            Log.i(TAG, key + " -> Siri");
        } catch (Throwable t) {
            Log.e(TAG, key + ": Siri failed", t);
        }
    }
}
