package com.deflight.buttonmapper.root;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The car's button devices (the input devices whose name starts "daudio", except the knob:
 * on a US Ioniq 6, 260507, every head-unit and steering-wheel button arrives on
 * daudio_wp_daudioplus_ceev_us, /dev/input/event1). For each one this makes an identical copy
 * through /dev/uinput (same name and ids, so Android gives it the same key layout), and while
 * any button is bound it takes the car's device for itself (EVIOCGRAB) and hands every press
 * it doesn't take to the copy. When the service stops, the kernel gives the car's device back.
 * A button's name comes from its scan code through the car's own key layout file (the one
 * dumpsys input names for the device) and HMG-API's key names (Store.KEYS).
 */
final class Buttons {
    private Buttons() {}

    static final int EV_SYN = 0, EV_KEY = 1;

    /** HMG-API's key names to the car's KeyEvent names (as in the HMG-API version's Choices.KEYCODES) */
    static final Map<String, String> CODE_OF = new HashMap<String, String>();
    static final Map<String, String> NAME_OF = new HashMap<String, String>();
    static {
        String[] k = { "custom", "SHORTCUT_CUSTOM", "wheel_custom", "SHORTCUT_SWRC_CUSTOM", "home", "SHORTCUT_HOME",
                "map", "SHORTCUT_MAP", "navi", "SHORTCUT_NAVI", "media", "SHORTCUT_MEDIA", "radio", "SHORTCUT_RADIO",
                "phone", "SHORTCUT_PHONE", "setup", "SHORTCUT_SETUP", "seek_up", "SEEK_UP", "seek_down", "SEEK_DOWN",
                "tune_up", "TUNE_UP", "tune_down", "TUNE_DOWN", "tune_enter", "TUNE_ENTER", "mode", "SHORTCUT_MODE", "call", "CALL",
                "ptt", "SHORTCUT_PTT", "mute", "MUTE", "channel_up", "CHANNEL_UP", "channel_down", "CHANNEL_DOWN",
                "poi", "SHORTCUT_POI", "connect", "SHORTCUT_BLUELINK_CENTER",
                "wheel_volume_up", "WHEEL_VOLUME_UP", "wheel_volume_down", "WHEEL_VOLUME_DOWN" };
        for (int i = 0; i < k.length; i += 2) { CODE_OF.put(k[i], k[i + 1]); NAME_OF.put(k[i + 1], k[i]); }
    }

    static final class Dev {
        int index, fd = -1, copy = -1;
        String path, name, layout;
        boolean grabbed;
        /** scan codes the copy has down: let go before the car's device is given back */
        final java.util.Set<Integer> down = new java.util.HashSet<Integer>();
        /** scan code -> the key layout's KeyEvent name */
        final Map<Integer, String> code = new HashMap<Integer, String>();
        /** KeyEvent name -> its first scan code on this device */
        final Map<String, Integer> scan = new HashMap<String, Integer>();
    }

    static final List<Dev> devs = new ArrayList<Dev>();
    /** each bound button's presses; rebuilt when the bindings change */
    static final Map<String, Presses> presses = new HashMap<String, Presses>();
    static Map<String, List<Store.Binding>> bound = new HashMap<String, List<Store.Binding>>();

    /** finds the devices, makes their copies, starts reading them. Call on Bmd's thread. */
    static void start() {
        Map<String, String> layouts = layouts();
        for (String[] d : devices()) {
            String name = d[0], path = d[1];
            Dev v = new Dev();
            v.index = devs.size();
            v.path = path;
            v.name = name;
            v.layout = layouts.get(path);
            if (v.layout == null) v.layout = "/system/usr/keylayout/" + name + ".kl";
            readLayout(v);
            v.fd = Native.open(Native.z(path), Native.O_RDONLY);
            if (v.fd < 0) { Bmd.log(path + " (" + name + "): can't open: " + v.fd); continue; }
            byte[] nb = new byte[128];
            int n = Native.name(v.fd, nb);
            int[] id = new int[4];
            byte[] bits = new byte[96];
            int r1 = Native.id(v.fd, id), r2 = Native.keyBits(v.fd, bits);
            if (n <= 0 || r1 < 0 || r2 < 0) { Bmd.log(path + ": can't read its details (" + n + ", " + r1 + ", " + r2 + ")"); Native.close(v.fd); continue; }
            v.copy = Native.uinput(java.util.Arrays.copyOf(nb, n + 1), id, bits);
            if (v.copy < 0) { Bmd.log(path + ": can't make its copy: " + v.copy); Native.close(v.fd); continue; }
            Bmd.log(path + " \"" + name + "\" (layout " + v.layout + ", " + v.code.size() + " keys): copy made");
            devs.add(v);
            read(v);
        }
        if (devs.isEmpty()) Bmd.log("no button device found: the buttons stay the car's own");
        rebind();
    }

    /** "daudio..." devices from /proc/bus/input/devices, not knobs and not our own copies: {name, /dev/input/eventN} */
    static List<String[]> devices() {
        List<String[]> l = new ArrayList<String[]>();
        try {
            BufferedReader r = new BufferedReader(new FileReader("/proc/bus/input/devices"));
            String line, name = null, phys = null, ev = null;
            while (true) {
                line = r.readLine();
                if (line == null || line.trim().length() == 0) {
                    if (name != null && ev != null && name.startsWith("daudio") && !name.endsWith("_knob") && !"deflight-bm".equals(phys))
                        l.add(new String[] { name, "/dev/input/" + ev });
                    name = phys = ev = null;
                    if (line == null) break;
                    continue;
                }
                if (line.startsWith("N: Name=")) name = line.substring(8).replace("\"", "").trim();
                else if (line.startsWith("P: Phys=")) phys = line.substring(8).trim();
                else if (line.startsWith("H: Handlers=")) {
                    for (String h : line.substring(12).trim().split(" ")) if (h.startsWith("event")) ev = h;
                }
            }
            r.close();
        } catch (Exception e) {
            Bmd.log("can't read the input devices: " + e);
        }
        return l;
    }

    /** each device's key layout file, from dumpsys input: path -> KeyLayoutFile */
    static Map<String, String> layouts() {
        Map<String, String> m = new HashMap<String, String>();
        try {
            Process p = Runtime.getRuntime().exec(new String[] { "dumpsys", "input" });
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line, path = null;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("Path: ")) path = line.substring(6).trim();
                else if (line.startsWith("KeyLayoutFile:") && path != null) {
                    String f = line.substring(14).trim();
                    if (f.length() > 0 && !m.containsKey(path)) m.put(path, f);
                    path = null;
                }
            }
            r.close();
            p.waitFor();
        } catch (Exception e) {
            Bmd.log("dumpsys input: " + e);
        }
        return m;
    }

    static void readLayout(Dev v) {
        try {
            BufferedReader r = new BufferedReader(new FileReader(new File(v.layout)));
            String line;
            boolean wheel = false;   // in the layout's "# steering wheel" part
            while ((line = r.readLine()) != null) {
                String t = line.trim();
                if (t.startsWith("#")) { wheel = t.toLowerCase(java.util.Locale.US).contains("steering wheel"); continue; }
                String[] w = t.split("\\s+");
                if (w.length < 3 || !"key".equals(w[0]) || "usage".equals(w[1])) continue;
                try {
                    int sc = Integer.parseInt(w[1]);
                    // the wheel's volume has its own scan codes but the same KeyEvent names as the
                    // head unit's: named apart here, so only the wheel's can be set
                    String n = wheel && ("VOLUME_UP".equals(w[2]) || "VOLUME_DOWN".equals(w[2])) ? "WHEEL_" + w[2] : w[2];
                    v.code.put(sc, n);
                    if (!v.scan.containsKey(w[2])) v.scan.put(w[2], sc);
                } catch (NumberFormatException e) { /* not a key line */ }
            }
            r.close();
        } catch (Exception e) {
            Bmd.log(v.path + ": no key layout (" + v.layout + "): " + e);
        }
    }

    static void read(final Dev v) {
        Thread t = new Thread("ButtonMapper " + v.path) {
            @Override public void run() {
                int[] e = new int[3];
                while (true) {
                    int r = Native.read(v.fd, e);
                    if (r < 0) {
                        if (r == -4) continue;   // EINTR
                        Bmd.log(v.path + ": read stopped: " + r);
                        return;
                    }
                    if (e[0] != EV_KEY) continue;   // SYN: a copy gets its own after each key
                    final int[] ev = { v.index, e[1], e[2] };
                    Bmd.h.post(new Runnable() { @Override public void run() { key(ev); } });
                }
            }
        };
        t.setDaemon(true);
        t.start();
    }

    /** one key event from the car's device {device, scan code, value 1 down / 0 up / 2 repeat}. Bmd's thread. */
    static void key(int[] ev) {
        Dev v = devs.get(ev[0]);
        if (!v.grabbed) return;   // Android has the car's device itself
        String code = v.code.get(ev[1]);
        String name = code == null ? null : NAME_OF.get(code);
        Presses p = name == null ? null : presses.get(name);
        if (Bmd.debug) Bmd.log("key " + v.path + " scan " + ev[1] + " " + code + " (" + name + ") " + ev[2] + (p != null ? " bound" : ""));
        if (p == null || !p.holdsBack()) { pass(ev); return; }
        if (ev[2] == 1) p.down(ev);
        else if (ev[2] == 0) p.up(ev);
        else if (ev[2] == 2) { /* the car's device has no repeat; Android repeats keys itself */ }
    }

    /** an event to the device's copy, then a SYN */
    static void pass(int[] ev) {
        Dev v = devs.get(ev[0]);
        Native.emit(v.copy, EV_KEY, ev[1], ev[2]);
        Native.emit(v.copy, EV_SYN, 0, 0);
        if (ev[2] == 1) v.down.add(ev[1]);
        else if (ev[2] == 0) v.down.remove(ev[1]);
    }

    /** the bindings changed (Store.set): new presses per button, devices taken or given back. Bmd's thread. */
    static void rebind() {
        Map<String, List<Store.Binding>> b = Store.bindings;
        bound = b;
        for (Map.Entry<String, Presses> e : presses.entrySet()) {
            if (!e.getValue().idle()) e.getValue().replay();   // a press in progress goes to the car
        }
        presses.clear();
        for (final Map.Entry<String, List<Store.Binding>> e : b.entrySet()) {
            final String key = e.getKey();
            Presses p = new Presses(new Presses.Out() {
                @Override public void fire(String press) { Buttons.fire(key, press); }
                @Override public void replay(List<int[]> events) { for (int[] x : events) pass(x); }
                @Override public void later(Runnable r, long ms) { Bmd.h.postDelayed(r, ms); }
                @Override public void cancel(Runnable r) { Bmd.h.removeCallbacks(r); }
            });
            for (Store.Binding x : e.getValue()) p.bind(x.press, true);
            presses.put(key, p);
        }
        settle();
        StringBuilder s = new StringBuilder();
        for (List<Store.Binding> l : b.values()) for (Store.Binding x : l) s.append(s.length() == 0 ? "" : ", ").append(x);
        Bmd.log("bindings: " + (s.length() == 0 ? "none (the car's own buttons)" : s));
    }

    /** takes the car's devices while anything is bound, gives them back when nothing is */
    static void settle() {
        boolean want = !bound.isEmpty();
        for (Dev v : devs) {
            if (v.grabbed == want) continue;
            if (!want) {
                for (int sc : new ArrayList<Integer>(v.down)) pass(new int[] { v.index, sc, 0 });
            }
            int r = Native.grab(v.fd, want ? 1 : 0);
            if (r < 0) { Bmd.log(v.path + ": " + (want ? "take" : "give back") + " failed: " + r); continue; }
            v.grabbed = want;
            Bmd.log(v.path + (want ? ": taken (presses go through Button Mapper)" : ": given back to the car"));
        }
    }

    static void fire(String key, String press) {
        List<Store.Binding> l = bound.get(key);
        if (l == null) return;
        for (Store.Binding b : l) {
            if (!b.press.equals(press)) continue;
            Bmd.log(key + " " + press + " -> " + (b.send != null ? "the car gets " + b.send : b.broadcast));
            if (b.send != null) send(b.send);
            else Am.toApp(b.broadcast, key, press);
        }
    }

    /** the car sees a press of another of its buttons (HMG-API name or KeyEvent name): down, up 50 ms later, on the copy */
    static boolean send(String which) {
        String code = CODE_OF.containsKey(which) ? CODE_OF.get(which) : which;
        for (final Dev v : devs) {
            final Integer sc = v.scan.get(code);
            if (sc == null) continue;
            Native.emit(v.copy, EV_KEY, sc, 1);
            Native.emit(v.copy, EV_SYN, 0, 0);
            Bmd.h.postDelayed(new Runnable() {
                @Override public void run() {
                    Native.emit(v.copy, EV_KEY, sc, 0);
                    Native.emit(v.copy, EV_SYN, 0, 0);
                }
            }, 50);
            return true;
        }
        Bmd.log("send " + which + ": no button device has " + code);
        return false;
    }
}
