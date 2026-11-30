package com.deflight.buttonmapper.root;

import android.content.Intent;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.KeyEvent;

import java.lang.reflect.Method;

/**
 * Android calls made as root (this service runs as uid 0, which the activity manager treats
 * like the system): broadcasts to the app, opening the car's screens the way its home menu
 * does (the HMG-API version asks a hook in the home menu for that), starting the app's
 * profile watcher, and Back as the car's button device sends it. Reflection on the KitKat
 * IActivityManager: the same calls am makes.
 */
final class Am {
    private Am() {}

    static final String APP = "com.deflight.buttonmapper";
    static final int FLAG_INCLUDE_STOPPED_PACKAGES = 0x20;

    static Object am() throws Exception {
        return Class.forName("android.app.ActivityManagerNative").getMethod("getDefault").invoke(null);
    }

    static Method find(Object o, String name, int params) {
        for (Method m : o.getClass().getMethods()) if (m.getName().equals(name) && m.getParameterTypes().length == params) return m;
        return null;
    }

    /** a button's press to the app: its PRESS or FOUND broadcast, extras as HMG-API sends them */
    static void toApp(String action, String key, String press) {
        broadcast(new Intent(action).setPackage(APP).addFlags(FLAG_INCLUDE_STOPPED_PACKAGES)
                .putExtra("hmgapi.key", key).putExtra("hmgapi.press", press));
    }

    static boolean broadcast(Intent i) {
        try {
            Object am = am();
            // 4.4: broadcastIntent(caller, intent, resolvedType, resultTo, resultCode, resultData, map,
            //      requiredPermission, appOp, serialized, sticky, userId)
            Method m = find(am, "broadcastIntent", 12);
            if (m != null) {
                m.invoke(am, null, i, null, null, 0, null, null, null, -1, false, false, 0);
                return true;
            }
            m = find(am, "broadcastIntent", 11);   // before 4.3: no appOp
            if (m != null) {
                m.invoke(am, null, i, null, null, 0, null, null, null, false, false, 0);
                return true;
            }
            Bmd.log("broadcast " + i.getAction() + ": no broadcastIntent");
        } catch (Throwable t) {
            Bmd.log("broadcast " + i.getAction() + ": " + t);
        }
        return false;
    }

    static boolean startActivity(Intent i) {
        try {
            Object am = am();
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            // 4.4: startActivityAsUser(caller, callingPackage, intent, resolvedType, resultTo, resultWho,
            //      requestCode, flags, profileFile, profileFd, options, userId)
            Method m = find(am, "startActivityAsUser", 12);
            if (m == null) { Bmd.log("start " + i + ": no startActivityAsUser"); return false; }
            Object r = m.invoke(am, null, null, i, null, null, null, 0, 0, null, null, null, 0);
            int code = r instanceof Integer ? (Integer) r : 0;
            if (code < 0) Bmd.log("start " + i.getComponent() + ": activity manager said " + code);
            return code >= 0;
        } catch (Throwable t) {
            Bmd.log("start " + i + ": " + t);
            return false;
        }
    }

    static boolean startService(Intent i) {
        try {
            Object am = am();
            Method m = find(am, "startService", 4);   // startService(caller, service, resolvedType, userId)
            if (m == null) return false;
            Object r = m.invoke(am, null, i, null, 0);
            return r != null;
        } catch (Throwable t) {
            Bmd.log("start service " + i.getComponent() + ": " + t);
            return false;
        }
    }

    /** Android's key code (BACK ...) as the car's button device sends it: injected with that device's id */
    static boolean injectKey(int code) {
        try {
            int dev = carKeys(), src = InputDevice.SOURCE_KEYBOARD;
            long t = SystemClock.uptimeMillis();
            Object im = Class.forName("android.hardware.input.InputManager").getMethod("getInstance").invoke(null);
            Method inject = im.getClass().getMethod("injectInputEvent", android.view.InputEvent.class, int.class);
            inject.invoke(im, new KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0, 0, dev, 0, 0, src), 0);
            inject.invoke(im, new KeyEvent(t, SystemClock.uptimeMillis(), KeyEvent.ACTION_UP, code, 0, 0, dev, 0, 0, src), 0);
            return true;
        } catch (Throwable t) {
            Bmd.log("key " + code + ": " + t);
            return false;
        }
    }

    /** the car's button device (name "daudio..."), else the first real keyboard, else 0 */
    static int carKeys() {
        int any = 0;
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice d = InputDevice.getDevice(id);
            if (d == null || d.isVirtual() || (d.getSources() & InputDevice.SOURCE_KEYBOARD) != InputDevice.SOURCE_KEYBOARD) continue;
            String n = d.getName() == null ? "" : d.getName().toLowerCase();
            if (n.startsWith("daudio") && !n.endsWith("_knob")) return id;
            if (any == 0) any = id;
        }
        return any;
    }
}
