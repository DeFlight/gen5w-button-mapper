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
 *   CarPlayService.registerIntentFilter (private, called once from onCreate)
 *                                    -> created(service): keep it, listen for REQUEST_UI, and add a
 *                                    stock listener (addCarPlayServiceListener) whose
 *                                    onSessionStarted / onSessionFinalized / onSessionFailed
 *                                    -> session(service, on): PHONE to the app
 *   CarPlayService.createCarPlay     sets its Home and Back arguments true and its playback
 *                                    config to PlayOrPause (no call here)
 * onCreate and the session methods themselves are left alone: other packages change them, and
 * NEMESIS refuses two packages that change the same method (issue #4).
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
            listen(s);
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

    /** a stock ICarPlayServiceListener (a proxy) that only answers the session's start and end */
    static void listen(final Object s) throws Exception {
        ClassLoader cl = s.getClass().getClassLoader();
        Class<?> l = Class.forName("com.daudio.app.dipo.telechips.ICarPlayServiceListener", false, cl);
        Object p = java.lang.reflect.Proxy.newProxyInstance(cl, new Class<?>[] { l }, new java.lang.reflect.InvocationHandler() {
            @Override public Object invoke(Object proxy, Method m, Object[] a) {
                String n = m.getName();
                if (m.getDeclaringClass() == Object.class) {
                    if ("equals".equals(n)) return proxy == a[0];
                    if ("hashCode".equals(n)) return System.identityHashCode(proxy);
                    if ("toString".equals(n)) return "ButtonMapper.CarPlayListener";
                    return null;
                }
                if ("onSessionStarted".equals(n)) session(s, true);
                else if ("onSessionFinalized".equals(n) || "onSessionFailed".equals(n)) session(s, false);
                return null;
            }
        });
        s.getClass().getMethod("addCarPlayServiceListener", l).invoke(s, p);
    }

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
