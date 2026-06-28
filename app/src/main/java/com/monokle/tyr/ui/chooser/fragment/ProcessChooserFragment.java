package com.monokle.tyr.ui.chooser.fragment;

import android.app.ActivityManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;

import androidx.recyclerview.widget.RecyclerView;

import com.monokle.tyr.ui.chooser.ProcessModel;
import com.monokle.tyr.ui.chooser.adapter.ProcessListAdapter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executors;

public class ProcessChooserFragment extends BaseChooserFragment<ProcessModel> {

    @Override
    protected String getTargetTypeLabel() {
        return "Process";
    }

    @Override
    protected void loadDataAsync() {
        Executors.newSingleThreadExecutor().execute(() -> {
            // 1. Get a Set of all installed package names for fast lookup
            List<ApplicationInfo> packages = requireContext().getPackageManager().getInstalledApplications(0);
            Set<String> installedApps = new HashSet<>();
            for (ApplicationInfo app : packages) {
                if (app.packageName != null) installedApps.add(app.packageName);
            }

            List<ProcessModel> filteredProcesses = new ArrayList<>();
            Process process = null;
            BufferedReader reader = null;
            String errorMessage = null;

            try {
                process = Runtime.getRuntime().exec(new String[]{"su", "-c", "ps -A -o USER,PID,NAME"});
                reader = new BufferedReader(new InputStreamReader(process.getInputStream()));

                String line;
                boolean firstLine = true;
                while ((line = reader.readLine()) != null) {
                    if (firstLine) { firstLine = false; continue; }

                    String[] parts = line.trim().split("\\s+");
                    if (parts.length >= 3) {
                        String user = parts[0];
                        String pid = parts[1];
                        String name = parts[2];

                        if (isInstalledApp(name, installedApps)) {
                            filteredProcesses.add(new ProcessModel(pid, user, name));
                        }
                    }
                }
                process.waitFor();
            } catch (Exception e) {
                errorMessage = "Failed to list processes: " + e.getMessage();
            } finally {
                try { if (reader != null) reader.close(); } catch (IOException ignored) {}
                if (process != null) process.destroyForcibly();
            }

            final String finalError = errorMessage;
            final List<ProcessModel> finalList = filteredProcesses;
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    this.dataList = finalList;
                    if (finalError != null) {
                        binding.textSelectedApp.setText(finalError);
                    } else {
                        binding.textSelectedApp.setText("Found " + finalList.size() + " app processes");
                    }
                });
            }
        });
    }

    // Helper to check if the process is an app
    private boolean isInstalledApp(String processName, Set<String> installedApps) {
        // Direct match (e.g., com.android.chrome)
        if (installedApps.contains(processName)) return true;

        // Check for sub-processes (e.g., com.android.chrome:sandboxed_process)
        if (processName.contains(":")) {
            String baseName = processName.split(":")[0];
            return installedApps.contains(baseName);
        }
        return false;
    }

    @Override
    protected RecyclerView.Adapter onCreateAdapter(List<ProcessModel> data) {
        // Pass the ProcessModel list to your adapter
        return new ProcessListAdapter(data, requireContext().getPackageManager(), process -> {
            onItemSelected(process.pid, process.name);
        });
    }


}