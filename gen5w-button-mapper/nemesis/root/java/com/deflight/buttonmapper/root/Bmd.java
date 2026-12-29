package com.deflight.buttonmapper.root;

import android.content.ComponentName;
import android.content.Intent;
import android.net.LocalServerSocket;
import android.net.LocalSocket;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.KeyEvent;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Button Mapper's root service for the NEMESIS version (NEMESIS starts it at boot:
 * svc/bmd.sh runs it with app_process as root). It does what HMG-API does for the HMG-API
 * version: watches the car's buttons (Buttons), keeps the owner's settings (Store) and answers
 * the app on the abstract socket @deflight.buttonmapper with HMG-API's daemon's framing:
 *   setting-get                the saved values
 *   setting-set <json>         replaces them; the button bindings follow at once
 *   open <intent uri> <0|1>    starts that activity (0) or sends that broadcast (1) as root,
 *                              the way the car's home menu would
 *   back                       Android's Back from the car's button device
 *   key <KeyEvent name>        the car sees a press of that button (SEEK_UP ...)
 *   ping                       the version
 * Only the app, the system, shell and root may ask. Logs to stdout (NEMESIS keeps it in
 * /data/nemesis/logs/deflight.buttonmapper/bmd.log) and logcat (tag ButtonMapperRoot).
 */
public final class Bmd {
    private Bmd() {}

    static final String VERSION = "1.3.7";
    static final String TAG = "ButtonMapperRoot", SOCKET = "deflight.buttonmapper";
    static final File DATA = new File("/data/local/deflight-buttonmapper");
    static Handler h;
    static volatile boolean debug;
    static final SimpleDateFormat TIME = new SimpleDateFormat("MM-dd HH:mm:ss");

    public static void main(String[] args) {
        try {
            Looper.prepareMainLooper();
            h = new Handler();
            log("Button Mapper root service " + VERSION + " starting");
            // the HMG-API version is on this unit: it has the buttons, this one stays idle
            if (new File("/data/hmgapi/mods/gen5w-button-mapper/mod.json").isFile()) {
                log("the HMG-API version of Button Mapper is installed: this copy does nothing (remove one of them)");
                while (true) Thread.sleep(3600000L);
            }
            System.load(args.length > 0 ? args[0] : "/data/nemesis/apps/deflight.buttonmapper/lib/libbmd.so");
            DATA.mkdirs();
            chmod(DATA, "700");
            File f = new File(DATA, "settings.json");
            File hmgapi = new File("/data/hmgapi/settings/gen5w-button-mapper.json");
            if (!f.exists() && hmgapi.isFile()) {   // first start: the owner's buttons from the HMG-API version
                try {
                    Store.file = f;
                    Store.set(new String(Store.readAll(hmgapi), "UTF-8"));
                    log("buttons copied from the HMG-API version's settings");
                } catch (Exception e) {
                    log("HMG-API version's settings not copied: " + e);
                }
            }
            Store.load(f);
            debug = "1".equals(prop("debug.buttonmapper.keys"));
            waitFor("input");
            Buttons.start();
            server();
            new Thread("ButtonMapper climate") {   // the car's climate state, ahead of the first climate press
                @Override public void run() { try { Climate.state(); } catch (Throwable t) { log("climate: " + t); } }
            }.start();
            h.post(new Runnable() { @Override public void run() { afterBoot(0); } });
            Looper.loop();
        } catch (Throwable t) {
            log("stopped: " + t);
            t.printStackTrace();
            System.exit(1);
        }
    }

    static void log(String s) {
        synchronized (TIME) {
            System.out.println(TIME.format(new Date()) + " " + s);
            System.out.flush();
        }
        Log.i(TAG, s);
    }

    static String prop(String k) {
        try {
            return (String) Class.forName("android.os.SystemProperties").getMethod("get", String.class, String.class).invoke(null, k, "");
        } catch (Throwable t) {
            return "";
        }
    }

    static void chmod(File f, String mode) {
        try { Runtime.getRuntime().exec(new String[] { "chmod", mode, f.getPath() }).waitFor(); } catch (Exception e) { /* best effort */ }
    }

    /** waits for an Android system service (the input service: the car's buttons have a key layout) */
    static void waitFor(String service) throws Exception {
        Class<?> sm = Class.forName("android.os.ServiceManager");
        for (int i = 0; ; i++) {
            if (sm.getMethod("getService", String.class).invoke(null, service) != null) return;
            if (i == 0) log("waiting for Android (" + service + ")");
            Thread.sleep(1000);
        }
    }

    /** once Android has booted: starts the app's profile watcher (it tells the app when the car's profile changes) */
    static void afterBoot(final int tries) {
        if (!"1".equals(prop("sys.boot_completed"))) {
            h.postDelayed(new Runnable() { @Override public void run() { afterBoot(tries); } }, 2000);
            return;
        }
        boolean ok = Am.startService(new Intent().setComponent(new ComponentName(Am.APP, Am.APP + ".Watch")));
        log(ok ? "app's profile watcher started" : "app's profile watcher not started (is the app installed?)");
        if (!ok && tries < 5) h.postDelayed(new Runnable() { @Override public void run() { afterBoot(tries + 1); } }, 30000);
    }

    // ---- the socket ----

    static void server() throws IOException {
        final LocalServerSocket ss = new LocalServerSocket(SOCKET);
        Thread t = new Thread("ButtonMapper socket") {
            @Override public void run() {
                while (true) {
                    try {
                        final LocalSocket s = ss.accept();
                        new Thread("ButtonMapper call") {
                            @Override public void run() { serve(s); }
                        }.start();
                    } catch (Throwable e) {
                        log("socket: " + e);
                        try { Thread.sleep(1000); } catch (InterruptedException x) { return; }
                    }
                }
            }
        };
        t.setDaemon(true);
        t.start();
        log("listening on @" + SOCKET);
    }

    static int appUid = -1;

    static boolean allowed(int uid) {
        if (uid == 0 || uid == 1000 || uid == 2000) return true;
        if (appUid < 0) appUid = uidOf(Am.APP);
        if (uid == appUid) return true;
        appUid = uidOf(Am.APP);   // reinstalled since
        return uid == appUid;
    }

    static int uidOf(String pkg) {
        try {
            BufferedReader r = new BufferedReader(new FileReader("/data/system/packages.list"));
            String line;
            while ((line = r.readLine()) != null) {
                String[] w = line.split(" ");
                if (w.length > 1 && w[0].equals(pkg)) { r.close(); return Integer.parseInt(w[1]); }
            }
            r.close();
        } catch (Exception e) { /* not installed */ }
        return -1;
    }

    static void serve(LocalSocket s) {
        OutputStream out = null;
        try {
            s.setSoTimeout(10000);
            out = s.getOutputStream();
            int uid = s.getPeerCredentials().getUid();
            DataInputStream in = new DataInputStream(s.getInputStream());
            byte[] magic = new byte[4];
            in.readFully(magic);
            if (magic[0] != 'L' || magic[1] != 'F' || magic[2] != 'D' || magic[3] != '1') { reply(out, 2, "bad request"); return; }
            int n = u32(in);
            if (n < 1 || n > 8) { reply(out, 2, "bad request"); return; }
            String[] a = new String[n];
            for (int i = 0; i < n; i++) {
                int len = u32(in);
                if (len < 0 || len > (1 << 20)) { reply(out, 2, "bad request"); return; }
                byte[] b = new byte[len];
                in.readFully(b);
                a[i] = new String(b, "UTF-8");
            }
            if (!allowed(uid)) { reply(out, 13, "not allowed (uid " + uid + ")"); log("refused " + a[0] + " from uid " + uid); return; }
            String r = call(a);
            if (r == null) reply(out, 0, "");
            else if (r.startsWith("!")) reply(out, 1, r.substring(1));
            else reply(out, 0, r);
        } catch (Throwable t) {
            log("call: " + t);
            try { if (out != null) reply(out, 1, t.toString()); } catch (Throwable x) { /* gone */ }
        } finally {
            try { s.close(); } catch (IOException e) { /* gone */ }
        }
    }

    /** null or text: done; "!reason": failed */
    static String call(String[] a) throws Exception {
        String op = a[0];
        if ("ping".equals(op)) return VERSION;
        if ("setting-get".equals(op)) return Store.get();
        if ("setting-set".equals(op)) {
            if (a.length < 2) return "!setting-set needs the settings";
            Store.set(a[1]);
            h.post(new Runnable() { @Override public void run() { Buttons.rebind(); } });
            return null;
        }
        if ("open".equals(op)) {
            if (a.length < 2) return "!open needs an intent";
            Intent i = Intent.parseUri(a[1], Intent.URI_INTENT_SCHEME);
            boolean broadcast = a.length > 2 && "1".equals(a[2]);
            boolean ok = broadcast ? Am.broadcast(i) : Am.startActivity(i);
            log("open " + (broadcast ? "broadcast " + i.getAction() : String.valueOf(i.getComponent())) + (ok ? "" : ": failed"));
            return ok ? null : "!not opened";
        }
        if ("back".equals(op)) return Am.injectKey(KeyEvent.KEYCODE_BACK) ? null : "!Back not sent";
        if ("hud".equals(op)) {   // the head-up display on/off, as Vehicle Settings does it
            String r = Hud.toggle(DATA);
            log(r);
            return r;
        }
        if ("hudmode".equals(op)) {   // the AR HUD's AR / standard display mode
            String r = Hud.mode(DATA);
            log(r);
            return r;
        }
        if ("hudup".equals(op) || "huddown".equals(op)) {   // HUD brightness, one level
            String r = Hud.bright("hudup".equals(op) ? 1 : -1);
            log(r);
            return r;
        }
        if ("seat".equals(op)) {   // a seat or wheel heat choice (Seats.run)
            if (a.length < 2) return "!seat needs what";
            String r = Seats.run(a[1], DATA);
            log(r);
            return r;
        }
        if ("clim".equals(op)) {   // a climate choice (Climate.run)
            if (a.length < 2) return "!clim needs what";
            String r = Climate.run(a[1]);
            log(r);
            return r;
        }
        if ("key".equals(op)) {
            if (a.length < 2) return "!key needs a key";
            final String k = a[1];
            final boolean[] ok = { false };
            final java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
            h.post(new Runnable() { @Override public void run() { ok[0] = Buttons.send(k); done.countDown(); } });
            done.await(2, java.util.concurrent.TimeUnit.SECONDS);
            if (ok[0]) return null;
            try {
                return Am.injectKey(KeyEvent.class.getField("KEYCODE_" + k).getInt(null)) ? null : "!" + k + " not sent";
            } catch (NoSuchFieldException e) {
                return "!no key " + k;
            }
        }
        return "!unknown call " + op;
    }

    static int u32(DataInputStream in) throws IOException {
        byte[] n = new byte[4];
        in.readFully(n);
        return (n[0] & 0xff) | (n[1] & 0xff) << 8 | (n[2] & 0xff) << 16 | (n[3] & 0xff) << 24;
    }

    static void reply(OutputStream out, int code, String text) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] t = text.getBytes("UTF-8");
        if (t.length > 0) { o.write('O'); w32(o, t.length); o.write(t); }
        o.write('X'); w32(o, 4); w32(o, code);
        out.write(o.toByteArray());
        out.flush();
    }

    static void w32(ByteArrayOutputStream o, int v) {
        o.write(v & 0xff); o.write(v >> 8 & 0xff); o.write(v >> 16 & 0xff); o.write(v >> 24 & 0xff);
    }
}
