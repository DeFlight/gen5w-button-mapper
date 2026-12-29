package com.deflight.buttonmapper.hooks;

import android.os.IBinder;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/**
 * Seat heat and ventilation, and the steering wheel heat, through the car's settings service
 * (USM, com.hkmc.usm.IUSMService), as the car's climate screen does, and as Gen5W Basic Seat
 * Comfort does on the car.
 *
 * A seat's state: 2 off, 3 / 4 / 5 ventilation low / medium / high, 6 / 7 / 8 heat low / medium /
 * high, sent with setFrontSeatHeatDrvStep / AstStep and setRearSeatHeatLeftStep / RightStep.
 * The wheel: the car's own wheel-heat button, pressed (1) and let go (0) with
 * setSWRC_SteeringwheelWarmerSet, a toggle. On a car whose USM doesn't answer for the wheel
 * (getSWRC_SteeringwheelHeatingOpt), the voice command's call instead
 * (IVRService.set_StrgWhlHeated_Cmd_AVN, 1 on, 0 off), on or off from the last one sent.
 */
final class Seats {
    private Seats() {}

    /** what: <seat>_<heat|vent>_<1..3> or <seat>_off (seat drv, ast, rl, rr), or wheel */
    static String run(String what, File dir) throws Exception {
        Object usm = Hud.usm();
        if ("wheel".equals(what)) return wheel(usm, dir);
        String[] w = what.split("_");
        String m = "drv".equals(w[0]) ? "setFrontSeatHeatDrvStep" : "ast".equals(w[0]) ? "setFrontSeatHeatAstStep"
                : "rl".equals(w[0]) ? "setRearSeatHeatLeftStep" : "rr".equals(w[0]) ? "setRearSeatHeatRightStep" : null;
        if (m == null || w.length < 2) return "seat " + what + ": unknown";
        int state = 2;
        if (!"off".equals(w[1])) {
            int level = Integer.parseInt(w[2]);
            if (level < 1 || level > 3) return "seat " + what + ": unknown level";
            state = "heat".equals(w[1]) ? 5 + level : 2 + level;
        }
        usm.getClass().getMethod(m, int.class).invoke(usm, state);
        return "seat: " + m + " " + state + " (" + what + ")";
    }

    static String wheel(Object usm, File dir) throws Exception {
        int opt;
        try {
            opt = (Integer) usm.getClass().getMethod("getSWRC_SteeringwheelHeatingOpt").invoke(usm);
        } catch (Throwable t) {
            opt = -1;
        }
        if (opt >= 0) {
            java.lang.reflect.Method set = usm.getClass().getMethod("setSWRC_SteeringwheelWarmerSet", int.class);
            set.invoke(usm, 1);
            Thread.sleep(150);
            set.invoke(usm, 0);
            return "wheel heat: the car's wheel-heat button pressed (option " + opt + ")";
        }
        boolean on = !last(dir);
        String name;
        try {
            name = (String) Class.forName("com.hkmc.Service").getField("VR_SERVICE").get(null);
        } catch (Throwable t) {
            name = "com.hkmc.micom.vr";
        }
        IBinder b = (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, name);
        if (b == null) return "wheel heat: no " + name + " service";
        Object vr = Class.forName("com.hkmc.vr.IVRService$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
        vr.getClass().getMethod("set_StrgWhlHeated_Cmd_AVN", int.class).invoke(vr, on ? 1 : 0);
        save(dir, on);
        return "wheel heat " + (on ? "on" : "off") + " (voice command's call; USM doesn't answer for the wheel)";
    }

    static boolean last(File dir) {
        try {
            FileInputStream in = new FileInputStream(new File(dir, "wheel-heat"));
            int c = in.read();
            in.close();
            return c == '1';
        } catch (Exception e) {
            return false;
        }
    }

    static void save(File dir, boolean on) {
        try {
            dir.mkdirs();
            FileOutputStream out = new FileOutputStream(new File(dir, "wheel-heat"));
            out.write(on ? '1' : '0');
            out.close();
        } catch (Exception e) {
        }
    }
}
