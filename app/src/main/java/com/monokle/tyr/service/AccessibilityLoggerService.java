package com.monokle.tyr.service;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class AccessibilityLoggerService extends AccessibilityService {

    private static final String event_log = "accessibility_log.txt";
    private static final String id_log = "accessibility_id.txt";
    private static final String allviews_log = "accessibility_allviews.txt";
    private static final String subfolder = "Accessibility";
    private String selectedPackage;

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        SharedPreferences prefs = getSharedPreferences("monitoring_app", MODE_PRIVATE);
        selectedPackage = prefs.getString("selected_app_package", null);
        if (selectedPackage == null || event == null) return;

        String eventPackageName = event.getPackageName() != null ? event.getPackageName().toString() : "";
        if (!eventPackageName.equals(selectedPackage)) return;

        printAllViews(event.getSource());
        JSONObject accessibilityobject = new JSONObject();
        switch (event.getEventType()) {
            case AccessibilityEvent.TYPE_VIEW_FOCUSED:
                parseevent(event, accessibilityobject, "Focus"); break;
            case AccessibilityEvent.TYPE_VIEW_CLICKED:
                parseevent(event, accessibilityobject, "Clicked"); break;
            case AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED:
                parseevent(event, accessibilityobject, "Text"); break;
            case AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED:
                parseevent(event, accessibilityobject, "Notif"); break;
        }

        if (accessibilityobject.length() > 0) {
            appendLogToInternalFile(event_log, accessibilityobject.toString());
        }
    }

    private void parseevent(AccessibilityEvent event, JSONObject obj, String event_type) {
        try {
            JSONObject tmp_text = new JSONObject();
            obj.put("timestamp", System.currentTimeMillis());
            obj.put("Event_type", event_type);
            obj.put("Package_name", event.getPackageName());
            if (event.getText() != null && !event.getText().isEmpty()) {
                tmp_text.put("Text", event.getText());
            }
            if (event.getContentDescription() != null && !event.getText().isEmpty()) {
                tmp_text.put("ContentDescription", event.getText());
            }
            if (tmp_text.length() > 0) {
                obj.put("data", tmp_text.toString());
            }
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    private void printAllViews(AccessibilityNodeInfo mNodeInfo) {
        if (mNodeInfo == null) return;

        try {
            if (mNodeInfo.getViewIdResourceName() != null && !mNodeInfo.getViewIdResourceName().equals("")) {
                String view_id = mNodeInfo.getViewIdResourceName();
                if (!stringInFile(id_log, view_id)) {
                    JSONObject tmp_text = new JSONObject();
                    tmp_text.put("timestamp", System.currentTimeMillis());
                    tmp_text.put("view_id", view_id);
                    appendLogToInternalFile(id_log, tmp_text.toString());
                }
            }

            if (mNodeInfo.getText() != null && !mNodeInfo.getText().toString().equals("")) {
                String text = mNodeInfo.getText().toString();
                if (!stringInFile(allviews_log, text)) {
                    JSONObject tmp_text = new JSONObject();
                    tmp_text.put("timestamp", System.currentTimeMillis());
                    tmp_text.put("value", text);
                    tmp_text.put("type", "Text");
                    appendLogToInternalFile(allviews_log, tmp_text.toString());
                }
            }

            if (mNodeInfo.getContentDescription() != null && !mNodeInfo.getContentDescription().toString().equals("")) {
                String contentDescription = mNodeInfo.getContentDescription().toString();
                if (!stringInFile(allviews_log, contentDescription)) {
                    JSONObject tmp_text = new JSONObject();
                    tmp_text.put("timestamp", System.currentTimeMillis());
                    tmp_text.put("value", contentDescription);
                    tmp_text.put("type", "Content description");
                    appendLogToInternalFile(allviews_log, tmp_text.toString());
                }
            }
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }

        for (int i = 0; i < mNodeInfo.getChildCount(); i++) {
            printAllViews(mNodeInfo.getChild(i));
        }
    }

    private void appendLogToInternalFile(String filename, String text) {
        File subdir = new File(getApplicationContext().getFilesDir(), subfolder);
        if (!subdir.exists()) subdir.mkdirs();

        File file = new File(subdir, filename);
        try (FileWriter fw = new FileWriter(file, true);
             BufferedWriter bw = new BufferedWriter(fw)) {
            bw.write(text);
            bw.newLine();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public boolean stringInFile(String filename, String search) {
        File dir = new File(getApplicationContext().getFilesDir(), subfolder);
        File file = new File(dir, filename);
        if (!file.exists()) return false;

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.contains(search)) return true;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public void onInterrupt() {}
}
