package com.deflight.buttonmapper.hooks;

import android.os.IBinder;

/**
 * The head-up display on or off, as the car's own Vehicle Settings does it (HKMC_VehicleSetting,
 * 260507, the same on the US Ioniq 6 and EV6: HeadUpUtils and the HUD checkbox). Its "Enable
 * Head-Up Display" switch exists only for HUD type 0 (IUSMService.getHUD_Type(), isSupportEnable-
 * HeadUpDisplay); on, there, is getHUD_Enable() 1, and it sends setHUD_Enable(1) to turn it off,
 * setHUD_Enable(2) to turn it on. Other types (the EV6's is 2) have no switch in the car's settings,
 * so nothing is sent (issue #6). Needs a system caller (root, or the system user).
 */
final class Hud {
    private Hud() {}

    /** turns it the other way: "HUD off", "HUD on", or why not */
    static String toggle() throws Exception {
        Object usm = usm();
        int enable = (Integer) usm.getClass().getMethod("getHUD_Enable").invoke(usm);
        int type = (Integer) usm.getClass().getMethod("getHUD_Type").invoke(usm);
        if (type != 0) return "HUD On/Off: not on this car (HUD type " + type + ", enable " + enable
                + "; the car's own settings have no HUD switch for it)";
        boolean on = enable == 1;
        usm.getClass().getMethod("setHUD_Enable", int.class).invoke(usm, on ? 1 : 2);
        return (on ? "HUD off" : "HUD on") + " (was enable " + enable + ", type " + type + ")";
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
