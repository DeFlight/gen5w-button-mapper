package com.deflight.buttonmapper.hooks;

import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;

/**
 * Climate choices: the car's own front climate service (DATC, com.hkmc.datc.IDATCService), as
 * the stock climate screen uses it. No CAN frames of our own.
 *
 * setFrontClimateControl(control, value), control ids from DATCFlag$DATCControl:
 *   0x32 / 0x31 driver / passenger temperature: 1 up, 2 down (one step of the car's own scale)
 *   0x05 fan level: 2..9 for levels 1..8        0x33 climate off: 1
 *   0x08 AUTO: 1 (the stock button always sends 1)
 *   0x09 A/C, 0x0b recirculation, 0x0a front defrost, 0x30 HEAT, 0x18 Driver Only: 1 on, 0 off
 *   0x16 SYNC: 2 on, 1 off
 * The values are the ones the stock climate screen sends (as found in ccNC's port of it, MIT,
 * JacobPantuso/ccnc-gen5w). The toggles and the fan need the car's state: it comes from the
 * service's listener (onDatcStatus, a DatcStatus read by its field names).
 * A car whose climate service says the head unit may not control the front climate
 * (supportFrontClimateControl false) gets nothing sent.
 */
final class Climate {
    private Climate() {}

    static final int TEMP_PS = 0x31, TEMP_DR = 0x32, FAN = 0x5, OFF = 0x33, AUTO = 0x8, AC = 0x9, DEFROST = 0xa,
            INTAKE = 0xb, SYNC = 0x16, DRIVER_ONLY = 0x18, HEAT = 0x30;

    static Object svc;
    static Binder listener;
    /** the last DatcStatus the car sent, or null */
    static volatile Object status;

    static Object service() throws Exception {
        if (svc != null) return svc;
        String name;
        try {
            name = (String) Class.forName("com.hkmc.Service").getField("DATC_SERVICE").get(null);
        } catch (Throwable t) {
            name = "com.hkmc.micom.datc";
        }
        IBinder b = (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, name);
        if (b == null) throw new IllegalStateException("no " + name + " service");
        svc = Class.forName("com.hkmc.datc.IDATCService$Stub").getMethod("asInterface", IBinder.class).invoke(null, b);
        return svc;
    }

    /** listens for the car's climate state (once); waits up to 1.5 s for the first one */
    static Object state() throws Exception {
        Object s = service();
        if (listener == null) {
            listener = new Binder() {
                @Override protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) {
                    if (code == 3) {   // IDATCListener.onDatcStatus(DatcStatus)
                        try {
                            data.enforceInterface("com.hkmc.datc.IDATCListener");
                            if (data.readInt() != 0) {
                                Object creator = Class.forName("com.hkmc.datc.DatcStatus").getField("CREATOR").get(null);
                                status = creator.getClass().getMethod("createFromParcel", Parcel.class).invoke(creator, data);
                                synchronized (Climate.class) { Climate.class.notifyAll(); }
                            }
                        } catch (Throwable t) { /* keep the last one */ }
                        return true;
                    }
                    if (code > 0 && code < 16777216) return true;   // the other callbacks: not needed
                    try { return super.onTransact(code, data, reply, flags); } catch (Exception e) { return false; }
                }
            };
            Object l = Class.forName("com.hkmc.datc.IDATCListener$Stub").getMethod("asInterface", IBinder.class).invoke(null, listener);
            Class<?> li = Class.forName("com.hkmc.datc.IDATCListener");
            s.getClass().getMethod("registerDATCListener", li, IBinder.class).invoke(s, l, listener);
        }
        long until = System.currentTimeMillis() + 1500;
        synchronized (Climate.class) {
            while (status == null && System.currentTimeMillis() < until) Climate.class.wait(100);
        }
        return status;
    }

    static int field(Object st, String name) throws Exception {
        java.lang.reflect.Field f = st.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.getInt(st);
    }

    static void send(int control, int value) throws Exception {
        Object s = service();
        s.getClass().getMethod("setFrontClimateControl", int.class, int.class).invoke(s, control, value);
    }

    static boolean allowed() throws Exception {
        Object s = service();
        return (Boolean) s.getClass().getMethod("supportFrontClimateControl").invoke(s);
    }

    /** one climate choice (the value after "clim"); what was done, for the log */
    static String run(String what) throws Exception {
        if (!allowed()) return "climate " + what + ": this car's climate service doesn't take front climate control from the head unit";
        if ("tempup".equals(what) || "tempdown".equals(what)) {
            send(TEMP_DR, "tempup".equals(what) ? 1 : 2);
            return "climate: driver temperature " + ("tempup".equals(what) ? "up" : "down");
        }
        if ("pstempup".equals(what) || "pstempdown".equals(what)) {
            send(TEMP_PS, "pstempup".equals(what) ? 1 : 2);
            return "climate: passenger temperature " + ("pstempup".equals(what) ? "up" : "down");
        }
        if ("auto".equals(what)) { send(AUTO, 1); return "climate: AUTO"; }
        if ("off".equals(what)) { send(OFF, 1); return "climate: off"; }
        Object st = state();
        if (st == null) return "climate " + what + ": the car hasn't sent its climate state, nothing sent";
        if ("fanup".equals(what) || "fandown".equals(what)) {
            boolean on = field(st, "mOpStatus") == 1;
            int b = field(st, "mMainBlowerLevel");
            int level = on && b >= 2 && b <= 9 ? b - 1 : 0;
            if ("fanup".equals(what)) {
                if (level >= 8) return "climate: fan already at 8";
                send(FAN, level + 2);
                return "climate: fan " + (level + 1) + " (was " + level + ")";
            }
            if (level <= 1) { if (on) send(OFF, 1); return "climate: fan down from " + level + ": climate off"; }
            send(FAN, level);
            return "climate: fan " + (level - 1) + " (was " + level + ")";
        }
        if ("ac".equals(what)) { boolean on = field(st, "mAcOnOff") == 1; send(AC, on ? 0 : 1); return "climate: A/C " + (on ? "off" : "on"); }
        if ("recirc".equals(what)) { boolean on = field(st, "mIntake") == 1; send(INTAKE, on ? 0 : 1); return "climate: recirculation " + (on ? "off" : "on"); }
        if ("defrost".equals(what)) {
            int m = field(st, "mDrMode");
            boolean on = m == 5 || m == 10;
            send(DEFROST, on ? 0 : 1);
            return "climate: front defrost " + (on ? "off" : "on") + " (mode was " + m + ")";
        }
        if ("heat".equals(what)) { boolean on = field(st, "mHeatOnOff") == 1; send(HEAT, on ? 0 : 1); return "climate: HEAT " + (on ? "off" : "on"); }
        if ("sync".equals(what)) {
            boolean on = field(st, "mSyncDisp") == 1;
            send(SYNC, on ? 1 : 2);
            return "climate: SYNC " + (on ? "off" : "on");
        }
        if ("driveronly".equals(what)) {
            int d = field(st, "mDriverOnly");
            if (d != 0 && d != 1) return "climate: Driver Only not on this car (reads " + d + ")";
            send(DRIVER_ONLY, d == 1 ? 0 : 1);
            return "climate: Driver Only " + (d == 1 ? "off" : "on");
        }
        return "climate " + what + ": unknown";
    }
}
