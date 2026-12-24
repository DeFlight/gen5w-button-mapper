package com.deflight.buttonmapper.hooks;

import android.os.IBinder;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/**
 * The head-up display, as the car's own Vehicle Settings does it (HKMC_VehicleSetting 260507, the
 * same code on the US Ioniq 6 and EV6). By HUD type (IUSMService.getHUD_Type()):
 *   type 0  an "Enable Head-Up Display" switch: on is getHUD_Enable() 1; setHUD_Enable(1) turns
 *           it off, setHUD_Enable(2) on (Ioniq 6).
 *   type 2  the AR HUD's Display mode (EV6): getHUD_ModeStatus() / setHUD_ModeStatus(), 1 off
 *           ("disable_hud"), 2 standard ("conventional_display_mode"), 3 AR ("ar_display_mode").
 *           On/Off goes between off and the last mode it was in (kept in dir/hud-mode), AR/Standard
 *           between 2 and 3 (issue #6).
 * Brightness (both types): getHUD_Brightness() / setHUD_Brightness(), 0..19 for the settings
 * screen's levels 1..20; Brighter / Dimmer move one level.
 * Other types: nothing is sent. Needs a system caller (root, or the system user).
 */
final class Hud {
    private Hud() {}

    static final int OFF = 1, STANDARD = 2, AR = 3;

    /** on/off: "HUD off", "HUD on", or why not */
    static String toggle(File dir) throws Exception {
        Object usm = usm();
        int type = call(usm, "getHUD_Type");
        if (type == 0) {
            int enable = call(usm, "getHUD_Enable");
            boolean on = enable == 1;
            set(usm, "setHUD_Enable", on ? 1 : 2);
            return (on ? "HUD off" : "HUD on") + " (type 0, was enable " + enable + ")";
        }
        if (type == 2) {
            int mode = call(usm, "getHUD_ModeStatus");
            if (mode == STANDARD || mode == AR) {
                save(dir, mode);
                set(usm, "setHUD_ModeStatus", OFF);
                return "HUD off (type 2, was mode " + mode + ")";
            }
            int back = saved(dir);
            set(usm, "setHUD_ModeStatus", back);
            return "HUD on, " + (back == AR ? "AR" : "standard") + " (type 2, was mode " + mode + ")";
        }
        return "HUD On/Off: not on this car (HUD type " + type + ")";
    }

    /** AR/Standard (AR HUDs only): the other display mode, turning the HUD on if it was off */
    static String mode(File dir) throws Exception {
        Object usm = usm();
        int type = call(usm, "getHUD_Type");
        if (type != 2) return "HUD AR/Standard: not on this car (HUD type " + type + ", no AR mode)";
        int mode = call(usm, "getHUD_ModeStatus");
        int to = mode == AR ? STANDARD : mode == STANDARD ? AR : saved(dir);
        save(dir, to);
        set(usm, "setHUD_ModeStatus", to);
        return "HUD " + (to == AR ? "AR" : "standard") + " (was mode " + mode + ")";
    }

    /** HUD brightness levels: Vehicle Settings' 20 (LEVEL_1..LEVEL_20), sent as 0..19 */
    static final int MAX_BRIGHT = 19;

    /** brighter (+1) or dimmer (-1) by one level, stopping at 1 and 20 */
    static String bright(int step) throws Exception {
        Object usm = usm();
        int b = call(usm, "getHUD_Brightness");
        if (b < 0 || b > MAX_BRIGHT) return "HUD brightness: not on this car (reads " + b + ")";
        int to = Math.max(0, Math.min(MAX_BRIGHT, b + step));
        if (to != b) set(usm, "setHUD_Brightness", to);
        return "HUD brightness " + (to + 1) + " of " + (MAX_BRIGHT + 1) + " (was " + (b + 1) + ")";
    }

    static int call(Object o, String m) throws Exception {
        return (Integer) o.getClass().getMethod(m).invoke(o);
    }

    static void set(Object o, String m, int v) throws Exception {
        o.getClass().getMethod(m, int.class).invoke(o, v);
    }

    /** the last mode the HUD was on in, standard when none was kept */
    static int saved(File dir) {
        try {
            FileInputStream in = new FileInputStream(new File(dir, "hud-mode"));
            int c = in.read();
            in.close();
            if (c == '0' + AR) return AR;
        } catch (Exception e) {
        }
        return STANDARD;
    }

    static void save(File dir, int mode) {
        try {
            dir.mkdirs();
            FileOutputStream out = new FileOutputStream(new File(dir, "hud-mode"));
            out.write('0' + mode);
            out.close();
        } catch (Exception e) {
        }
    }

    static Object usm() throws Exception {
        String name;
        try {
            name = (String) Class.forName("com.hkmc.Service").getField("USM_SERVICE").get(null);
        } catch (Throwable t) {
            name = "com.hkmc.micom.usm";
        }
        IBinder b = (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, name);
        if (b == null) throw new IllegalStateException("no " + name + " service");
        return Class.forName("com.hkmc.usm.IUSMService$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
    }
}
