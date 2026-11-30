package com.deflight.buttonmapper;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;

import com.hkmc.userprofile.UserProfileListener;
import com.hkmc.userprofile.UserProfileManager;

/**
 * NEMESIS version: tells the app when the car switches user profile, or a profile's name or
 * picture changes (the HMG-API version's hook in the home menu does this). The root service
 * starts it after boot; it stays running (START_STICKY) to keep the car's listener.
 */
public final class Watch extends Service {
    static boolean listening;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!listening) {
            try {
                new UserProfileManager(this).addListener(new UserProfileListener() {
                    @Override public void onUserSwitched(int user, boolean reset) { tell(user, "switched to " + user); }
                    @Override public void onUserNameChanged(int user, String name, boolean b) { tell(-1, "name changed"); }
                    @Override public void onProfileImageChanged(int user, int type, boolean b) { tell(-1, "picture changed"); }
                });
                listening = true;
                Log.i(Keys.TAG, "watching the car's user profiles");
            } catch (Throwable t) {
                Log.e(Keys.TAG, "user profiles not watched: profiles don't switch by themselves", t);
            }
        }
        return START_STICKY;
    }

    void tell(int user, String what) {
        sendBroadcast(new Intent(Keys.P + "PROFILE").setPackage(getPackageName()).putExtra("user", user));
        Log.i(Keys.TAG, "profile " + what);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
