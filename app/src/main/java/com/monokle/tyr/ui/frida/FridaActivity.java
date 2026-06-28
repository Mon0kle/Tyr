package com.monokle.tyr.ui.frida;

import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Toast;

import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.monokle.tyr.R;
import com.monokle.tyr.RootShell;
import com.monokle.tyr.ui.DropdownController;
import com.monokle.tyr.Utils;
import com.monokle.tyr.base.TyrActivity;
import com.monokle.tyr.databinding.FragmentFridaBinding;
import com.monokle.tyr.ui.log.LogFragment;
import com.monokle.tyr.ui.log.LogViewModel;

import org.json.JSONArray;
import org.json.JSONObject;
import org.tukaani.xz.XZInputStream;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class FridaActivity extends TyrActivity {

    private static final String GITHUB_API_URL = "https://api.github.com/repos/frida/frida/releases?per_page=15&page=1";
    private static final String PREFS_NAME = "FridaPrefs";

    private FragmentFridaBinding binding;
    private final List<FridaReleaseModel> releaseList = new ArrayList<>();
    private Handler monitorHandler = null;
    private Runnable pidMonitorRunnable = null;
    private RootShell shell;

    private int pid = -1;
    private String selectedVersionUrl = null;
    private String selectedVersionName = null;
    private LogViewModel logViewModel;
    private final FridaRepository repository = FridaRepository.getInstance();
    private boolean isAppDownloading = false;
    private FridaReleaseAdapter adapter;
    private DropdownController dropdownController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = FragmentFridaBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        getSupportFragmentManager().beginTransaction()
                .replace(R.id.log_container, new LogFragment())
                .commitNow();

        logViewModel = new ViewModelProvider(this).get(LogViewModel.class);
        repository.getLogs().observe(this, logs -> logViewModel.setLogs((java.util.List<String>) logs));
        shell = new RootShell();
        shell.start();

        dropdownController = new DropdownController(
                binding.buttonChooseVersion,
                binding.dropdownRecyclerView,
                binding.chevronIcon,
                getWindow());
        setupInitialUI();
        setupClickListeners();
        fetchReleases();
    }

    @Override
    protected void onResume() {
        super.onResume();
        int tmp_pid = Utils.getInt(this, "Frida_pid", -1);
        if (tmp_pid != -1) {
            pid = tmp_pid;
            switchToProcessLayout();
            startMonitoringPid();
            updateRunningStatusUI(pid);
        }
    }

    private void setupInitialUI() {
        binding.buttonChooseVersion.setEnabled(false);
        binding.buttonChooseVersion.setAlpha(0.5f);
        binding.textSelectedApp.setText(getString(R.string.frida_loading_versions));
        binding.buttonDownload.setEnabled(false);
        binding.buttonDownload.setAlpha(0.4f);
    }

    private void setupClickListeners() {
        binding.btnBack.setOnClickListener(v -> finish());
        binding.buttonChooseVersion.setOnClickListener(v -> {
            if (releaseList != null && !releaseList.isEmpty()) {
                dropdownController.toggle(() -> {
                    binding.dropdownRecyclerView.setLayoutManager(new LinearLayoutManager(this));
                    adapter = new FridaReleaseAdapter(releaseList, release -> {
                        repository.clearLogs();
                        selectedVersionUrl = release.downloadUrl;
                        selectedVersionName = release.tag;
                        log("Selected: " + selectedVersionName);
                        binding.buttonDownload.setEnabled(true);
                        binding.buttonDownload.setAlpha(1f);
                        dropdownController.close();
                    });
                    binding.dropdownRecyclerView.setAdapter(adapter);
                });
            } else {
                Toast.makeText(this, getString(R.string.frida_still_loading_toast), Toast.LENGTH_SHORT).show();
            }
        });
        binding.buttonDownload.setOnClickListener(v -> {
            if (selectedVersionUrl != null) {
                downloadFile(selectedVersionUrl, selectedVersionName + ".apk");
            } else {
                Toast.makeText(this, getString(R.string.frida_select_version_toast), Toast.LENGTH_SHORT).show();
            }
        });
        binding.buttonKillProcess.setOnClickListener(v -> killProcess());
    }

    private void updateRunningStatusUI(int pid) {
        runOnUiThread(() -> {
            binding.textProcessStatus.setText("Running with pid: " + pid);
            log("Frida already with pid: " + pid);
            binding.buttonKillProcess.setEnabled(true);
        });
    }

    private void log(String message) {
        log(message, false);
    }

    private void log(String message, boolean updateLastLine) {
        if (!updateLastLine) {
            repository.appendLog(message);
        } else {
            repository.replaceLastLog(message);
        }
    }

    private void saveReleasesToLocal(List<FridaReleaseModel> list) {
        try {
            JSONArray array = new JSONArray();
            for (FridaReleaseModel model : list) {
                JSONObject obj = new JSONObject();
                obj.put("name", model.name);
                obj.put("tag", model.tag);
                obj.put("url", model.downloadUrl);
                obj.put("filename", model.fileName);
                array.put(obj);
            }
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                    .edit().putString("cached_list", array.toString()).apply();
        } catch (Exception e) {
            log("Save error: " + e.getMessage());
        }
    }

    private boolean loadReleasesFromLocal() {
        String json = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getString("cached_list", null);
        if (json == null || json.isEmpty()) return false;
        try {
            JSONArray array = new JSONArray(json);
            List<FridaReleaseModel> temp = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                temp.add(new FridaReleaseModel(
                        obj.getString("name"), obj.getString("tag"),
                        obj.getString("url"), obj.getString("filename")));
            }
            runOnUiThread(() -> {
                releaseList.clear();
                releaseList.addAll(temp);
            });
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void fetchReleases() {
        if (!repository.isDownloading()) {
            repository.clearLogs();
        }
        log("Checking frida versions...");
        new Thread(() -> {
            boolean hasLocal = loadReleasesFromLocal();
            if (hasLocal) updateUI(true);
            try {
                SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
                String localLatest = prefs.getString("last_seen_version", "");

                URL url = new URL(GITHUB_API_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(5000);

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) response.append(line);

                JSONArray releases = new JSONArray(response.toString());
                if (releases.length() == 0) return;

                String latestGitHubTag = releases.getJSONObject(0).optString("tag_name");
                if (latestGitHubTag.equals(localLatest) && hasLocal) {
                    return;
                }

                log("Syncing with GitHub...");
                List<FridaReleaseModel> fetchedList = new ArrayList<>();
                String arch = getCpuArch();

                for (int i = 0; i < releases.length(); i++) {
                    JSONObject release = releases.getJSONObject(i);
                    String tag = release.optString("tag_name");
                    JSONArray assets = release.optJSONArray("assets");
                    if (assets != null) {
                        for (int j = 0; j < assets.length(); j++) {
                            JSONObject asset = assets.getJSONObject(j);
                            if (asset.getString("name").equals("frida-server-" + tag + "-android-" + arch + ".xz")) {
                                fetchedList.add(new FridaReleaseModel(tag, tag,
                                        asset.getString("browser_download_url"), asset.getString("name")));
                                break;
                            }
                        }
                    }
                }

                if (!fetchedList.isEmpty()) {
                    runOnUiThread(() -> {
                        releaseList.clear();
                        releaseList.addAll(fetchedList);
                        saveReleasesToLocal(releaseList);
                        prefs.edit().putString("last_seen_version", latestGitHubTag).apply();
                        updateUI(true);
                        log("Versions synchronized: " + latestGitHubTag);
                    });
                }
            } catch (Exception e) {
                log("Sync skipped (Offline/Error): " + e.getMessage());
            }
        }).start();
    }

    private void updateUI(boolean success) {
        if (binding == null) return;
        runOnUiThread(() -> {
            binding.buttonChooseVersion.setEnabled(success);
            binding.buttonChooseVersion.setAlpha(success ? 1f : 0.5f);
            if (success) {
                binding.buttonChooseVersion.setBackgroundResource(R.drawable.bg_selector_frida);
                binding.textSelectedApp.setText(getString(R.string.frida_select_a_version));
            }
        });
    }

    private void downloadFile(String xzUrl, String fileName) {
        File internalDir = getFilesDir();
        String xzFileName = xzUrl.substring(xzUrl.lastIndexOf('/') + 1);
        File xzFile = new File(internalDir, xzFileName);
        String extractedFileName = xzFileName.replace(".xz", "");
        File extractedFile = new File(internalDir, extractedFileName);

        if (extractedFile.exists()) {
            log("Version already downloaded.");
            runExecutableAsRootAndGetPid(extractedFile.getAbsolutePath());
            return;
        }

        if (!isAppDownloading) {
            isAppDownloading = true;
            repository.setDownloading(true);
            log("Downloading: " + xzUrl);
            new Thread(() -> {
                try {
                    URL url = new URL(xzUrl);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    try (InputStream in = new BufferedInputStream(conn.getInputStream());
                         FileOutputStream out = new FileOutputStream(xzFile)) {
                        byte[] buffer = new byte[8192];
                        int len;
                        while ((len = in.read(buffer)) != -1) out.write(buffer, 0, len);
                    }

                    log("Extracting...");
                    try (XZInputStream xzIn = new XZInputStream(new BufferedInputStream(new FileInputStream(xzFile)));
                         FileOutputStream out = new FileOutputStream(extractedFile)) {
                        byte[] buffer = new byte[8192];
                        int len;
                        while ((len = xzIn.read(buffer)) != -1) out.write(buffer, 0, len);
                    }

                    xzFile.delete();
                    runExecutableAsRootAndGetPid(extractedFile.getAbsolutePath());
                    runOnUiThread(() -> {
                        if (adapter != null) adapter.notifyDataSetChanged();
                        Toast.makeText(this, getString(R.string.frida_download_complete_toast), Toast.LENGTH_SHORT).show();
                    });
                    isAppDownloading = false;
                    repository.setDownloading(false);
                } catch (Exception e) {
                    log("Download/Extract error: " + e.getMessage());
                    isAppDownloading = false;
                    repository.setDownloading(false);
                }
            }).start();
        }
    }

    private void killProcess() {
        if (pid == -1) return;
        new Thread(() -> {
            try {
                Process su = Runtime.getRuntime().exec("su");
                DataOutputStream out = new DataOutputStream(su.getOutputStream());
                out.writeBytes("kill -9 " + pid + "\nexit\n");
                out.flush();
                su.waitFor();
                stopMonitoringPid();
                runOnUiThread(() -> {
                    log("Process " + pid + " killed.");
                    switchToSelectLayout();
                    Utils.saveInt(this, "Frida_pid", -1);
                });
            } catch (Exception e) {
                log("Kill error: " + e.getMessage());
            }
        }).start();
    }

    public void runExecutableAsRootAndGetPid(String path) {
        try {
            switchToProcessLayout();
            String fullCommand = "sh -c 'chmod 755 " + path + " && echo $$ && exec " + path + "'";
            Process su = Runtime.getRuntime().exec("su");
            DataOutputStream out = new DataOutputStream(su.getOutputStream());
            BufferedReader in = new BufferedReader(new InputStreamReader(su.getInputStream()));
            out.writeBytes(fullCommand + "\n");
            out.flush();

            String pidLine = in.readLine();
            if (pidLine != null && pidLine.matches("\\d+")) {
                pid = Integer.parseInt(pidLine);
                Utils.saveInt(this, "Frida_pid", pid);
                updateRunningStatusUI(pid);
                startMonitoringPid();
            }
        } catch (Exception e) {
            log("Execution error: " + e.getMessage());
        }
    }

    private void startMonitoringPid() {
        if (monitorHandler != null) stopMonitoringPid();
        monitorHandler = new Handler(Looper.getMainLooper());
        pidMonitorRunnable = new Runnable() {
            @Override
            public void run() {
                if (pid == -1) return;
                String res = shell.runCommand("ls /proc/" + pid);
                if (res.contains("No such file or directory")) {
                    log("Process " + pid + " has exited.");
                    switchToSelectLayout();
                    Utils.saveInt(FridaActivity.this, "Frida_pid", -1);
                } else {
                    monitorHandler.postDelayed(this, 2000);
                }
            }
        };
        monitorHandler.post(pidMonitorRunnable);
    }

    private void stopMonitoringPid() {
        if (monitorHandler != null) {
            monitorHandler.removeCallbacks(pidMonitorRunnable);
            monitorHandler = null;
        }
    }

    private void switchToSelectLayout() {
        runOnUiThread(() -> {
            binding.selectLayout.setVisibility(View.VISIBLE);
            binding.layoutProcess.setVisibility(View.GONE);
        });
    }

    private void switchToProcessLayout() {
        runOnUiThread(() -> {
            binding.selectLayout.setVisibility(View.GONE);
            binding.layoutProcess.setVisibility(View.VISIBLE);
        });
    }

    private String getCpuArch() {
        String abi = Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "unknown";
        if (abi.startsWith("arm64")) return "arm64";
        if (abi.startsWith("armeabi")) return "arm";
        if (abi.startsWith("x86_64")) return "x86_64";
        if (abi.startsWith("x86")) return "x86";
        return "unknown";
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopMonitoringPid();
        dropdownController.cleanup();
    }
}
