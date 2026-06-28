package com.monokle.tyr;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.InputStreamReader;

public class Utils {
    private static final String PREFS_NAME = "Settings";
    public static void saveInt(Context context, String key, int value) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putInt(key, value).apply();
    }

    public static void saveBool(Context context, String key, boolean value) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putBoolean(key, value).apply();
    }

    // Read an int
    public static int getInt(Context context, String key, int defaultValue) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getInt(key, defaultValue);
    }

    public static Boolean getBool(Context context, String key, boolean defaultValue) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(key, defaultValue);
    }
    public static boolean isDeviceRooted(Context context){
        return getBool(context,"isrooted",false);

    }

    public static void enableAccessibilityRooted(Context context) {
        try {
            // 1. Get current enabled services
            Process process = Runtime.getRuntime().exec("su");
            DataOutputStream os = new DataOutputStream(process.getOutputStream());
            BufferedReader is = new BufferedReader(new InputStreamReader(process.getInputStream()));

            // Command to get current services
            os.writeBytes("settings get secure enabled_accessibility_services\n");
            os.flush();

            String currentServices = is.readLine();
            if (currentServices == null || currentServices.equals("null")) {
                currentServices = "";
            }
            String servicePath="com.monokle.tyr/com.monokle.tyr.AccessibilityLoggerService"; //TODO rendre plus propre
            // 2. Append your service if not already there
            if (!currentServices.contains(servicePath)) {
                String newServices = currentServices.isEmpty()
                        ? servicePath
                        : currentServices + ":" + servicePath;

                // 3. Write the updated list
                os.writeBytes("settings put secure enabled_accessibility_services " + newServices + "\n");

                // 4. Ensure accessibility is globally enabled
                os.writeBytes("settings put secure accessibility_enabled 1\n");
            }

            os.writeBytes("exit\n");
            os.flush();
            process.waitFor();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void enableOverlayRooted(Context context) {
        try {
            String packageName = context.getPackageName();
            Process process = Runtime.getRuntime().exec("su");
            DataOutputStream os = new DataOutputStream(process.getOutputStream());
            os.writeBytes("appops set " + packageName + " SYSTEM_ALERT_WINDOW allow\n");
            os.writeBytes("settings put secure " + packageName + " android.permission.SYSTEM_ALERT_WINDOW 1\n");
            os.writeBytes("exit\n");
            os.flush();
            process.waitFor();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static boolean requestMagiskRoot() {
        Process process = null;
        try {
            process = Runtime.getRuntime().exec("su");
            DataOutputStream outputStream = new DataOutputStream(process.getOutputStream());
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));

            // Send a simple command
            outputStream.writeBytes("id\n");
            outputStream.flush();

            // Read the result
            String result = reader.readLine();
            outputStream.writeBytes("exit\n");
            outputStream.flush();
            process.waitFor();

            // Check if 'uid=0' is in the output (means root)
            return result != null && result.contains("uid=0");
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }
}
