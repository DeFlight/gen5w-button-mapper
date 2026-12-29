package com.deflight.buttonmapper.root;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The owner's saved values (the same settings the HMG-API version keeps in HMG-API: the app
 * reads and writes them through this service, Server's setting-get / setting-set) and the
 * button bindings they make, worked out the way the HMG-API version's mod.json "input" does:
 *   <key>_on        the press is taken: the app hears PRESS (short, replacing the car's press)
 *   <key>_hold_on   the hold is taken: PRESS (hold, replacing the car's hold)
 *   <key>_send / <key>_hold_send   the car gets another button's press instead (seek_up ...)
 *   finding         Choose my buttons: every button's press is taken and the app hears FOUND
 * The star keys (custom, wheel_custom) are bound like the others: this version sees their
 * presses itself, with no entry in the car's star menu.
 */
final class Store {
    private Store() {}

    static final String PRESS = "com.deflight.buttonmapper.PRESS", FOUND = "com.deflight.buttonmapper.FOUND";
    static final List<String> KEYS = Arrays.asList(
            "custom", "wheel_custom",
            "home", "map", "navi", "media", "radio", "phone", "setup", "seek_up", "seek_down", "tune_up", "tune_down", "tune_enter",
            "mode", "call", "ptt", "mute", "channel_up", "channel_down", "wheel_volume_up", "wheel_volume_down",
            "poi", "connect");
    /** the car keys a press may send (Choices.carKey) */
    static final List<String> SENDS = Arrays.asList("seek_up", "seek_down", "tune_up", "tune_down", "channel_up", "channel_down", "home", "call", "ptt");

    static final class Binding {
        final String key, press, broadcast, send;
        Binding(String key, String press, String broadcast, String send) {
            this.key = key; this.press = press; this.broadcast = broadcast; this.send = send;
        }
        @Override public String toString() {
            return key + " " + press + " -> " + (send != null ? "car key " + send : broadcast.substring(broadcast.lastIndexOf('.') + 1));
        }
    }

    static File file;
    static String saved = "{}";
    /** by button name */
    static volatile Map<String, List<Binding>> bindings = new HashMap<String, List<Binding>>();

    static synchronized void load(File f) {
        file = f;
        try {
            byte[] b = readAll(f);
            String t = new String(b, "UTF-8").trim();
            new JSONObject(t.length() == 0 ? "{}" : t);
            saved = t.length() == 0 ? "{}" : t;
        } catch (Exception e) {
            saved = "{}";
        }
        bindings = work(saved);
    }

    static synchronized String get() {
        return saved;
    }

    static synchronized void set(String json) throws Exception {
        JSONObject v = new JSONObject(json);   // refuses what isn't JSON
        String t = v.toString();
        File tmp = new File(file.getPath() + ".new");
        FileOutputStream o = new FileOutputStream(tmp);
        try {
            o.write(t.getBytes("UTF-8"));
            o.getFD().sync();
        } finally {
            o.close();
        }
        if (!tmp.renameTo(file)) throw new java.io.IOException("can't save " + file);
        saved = t;
        bindings = work(t);
    }

    static Map<String, List<Binding>> work(String json) {
        Map<String, List<Binding>> m = new HashMap<String, List<Binding>>();
        JSONObject v;
        try { v = new JSONObject(json); } catch (Exception e) { return m; }
        boolean finding = v.optBoolean("finding", false);
        for (String k : KEYS) {
            if (finding) {
                add(m, new Binding(k, "short", FOUND, null));
                continue;
            }
            if (v.optBoolean(k + "_on", false)) add(m, new Binding(k, "short", PRESS, null));
            String s = v.optString(k + "_send", "none");
            if (SENDS.contains(s)) add(m, new Binding(k, "short", null, s));
            if (v.optBoolean(k + "_hold_on", false)) add(m, new Binding(k, "hold", PRESS, null));
            s = v.optString(k + "_hold_send", "none");
            if (SENDS.contains(s)) add(m, new Binding(k, "hold", null, s));
        }
        return m;
    }

    static void add(Map<String, List<Binding>> m, Binding b) {
        List<Binding> l = m.get(b.key);
        if (l == null) m.put(b.key, l = new ArrayList<Binding>());
        l.add(b);
    }

    static byte[] readAll(File f) throws java.io.IOException {
        FileInputStream in = new FileInputStream(f);
        try {
            java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) o.write(b, 0, n);
            return o.toByteArray();
        } finally {
            in.close();
        }
    }
}
