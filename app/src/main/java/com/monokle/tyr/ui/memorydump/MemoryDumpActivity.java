package com.monokle.tyr.ui.memorydump;

import android.os.Bundle;

import androidx.lifecycle.ViewModelProvider;

import com.monokle.tyr.R;
import com.monokle.tyr.base.TyrActivity;
import com.monokle.tyr.databinding.FragmentMemoryDumpBinding;
import com.monokle.tyr.ui.chooser.fragment.ProcessChooserFragment;
import com.monokle.tyr.ui.log.LogFragment;
import com.monokle.tyr.ui.log.LogViewModel;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class MemoryDumpActivity extends TyrActivity {

    private FragmentMemoryDumpBinding binding;
    private LogViewModel logViewModel;
    private final MemoryDumpRepository repository = MemoryDumpRepository.getInstance();
    private ProcessChooserFragment chooserFragment;
    private volatile String selectedPid;
    private volatile String selectedProcessName;

    private static class MemoryRegion {
        long start, end;
        String perms, label;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = FragmentMemoryDumpBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        logViewModel = new ViewModelProvider(this).get(LogViewModel.class);

        // Mirror repository logs into LogViewModel so LogFragment always reflects live state
        repository.getLogs().observe(this, logs -> logViewModel.setLogs((List<String>) logs));

        getSupportFragmentManager().beginTransaction()
                .replace(R.id.log_container, new LogFragment())
                .commitNow();

        getSupportFragmentManager().setFragmentResultListener("chooser_result", this, (requestKey, bundle) -> {
            String pid = bundle.getString("selected_id");
            String processName = bundle.getString("selected_name");
            handleSelectedProcess(pid, processName);
        });

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnDownload.setEnabled(false);
        binding.btnDownload.setAlpha(0.4f);
        binding.btnDownload.setOnClickListener(v -> {
            if (selectedPid != null) {
                startDump();
            }
        });

        if (!repository.isDumping()) {
            repository.clearLogs();
            enableProcessChooser();
        }
    }

    private void handleSelectedProcess(String pid, String appName) {
        repository.clearLogs();
        selectedPid = pid;
        selectedProcessName = appName;
        log("Process selected: " + appName + " (PID: " + pid + ")");
        log("Press Extract to start the memory dump.");
        binding.btnDownload.setEnabled(true);
        binding.btnDownload.setAlpha(1f);
        // Keep the selector visible but lock it now that a process is chosen.
        if (chooserFragment != null) chooserFragment.setSelectorEnabled(false);
    }

    private void startDump() {
        log("Starting memory dump...");
        binding.btnDownload.setEnabled(false);
        binding.btnDownload.setAlpha(0.4f);

        File outputDir = getExternalFilesDir(null);
        if (outputDir != null) {
            long ts = System.currentTimeMillis() / 1000;
            File memoryDumpFolder = new File(outputDir, "memorydump_" + ts);
            log("Data will be extracted to: " + memoryDumpFolder.getAbsolutePath());
            if (!memoryDumpFolder.exists()) {
                if (!memoryDumpFolder.mkdirs()) {
                    log("Error creating output folder");
                    if (chooserFragment != null) chooserFragment.setSelectorEnabled(true);
                    binding.btnDownload.setEnabled(true);
                    binding.btnDownload.setAlpha(1f);
                    return;
                }
            }
            dumpAppMemory(Integer.parseInt(selectedPid), memoryDumpFolder.getAbsolutePath());
        }
    }

    private void enableProcessChooser() {
        if (isDestroyed() || isFinishing()) return;
        chooserFragment = new ProcessChooserFragment();
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.process_chooser_container, chooserFragment)
                .commitNow();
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

    public void dumpAppMemory(int pid, String outputFolder) {
        if (!repository.isDumping()) {
            repository.setDumping(true);
            int coreCount = Runtime.getRuntime().availableProcessors();
            ExecutorService executor = Executors.newFixedThreadPool(coreCount);
            AtomicInteger completedCount = new AtomicInteger(0);

            CompletableFuture.runAsync(() -> {
                List<MemoryRegion> regions = getProcessMaps(pid);
                List<MemoryRegion> targetRegions = regions.stream()
                        .filter(r -> r.perms.contains("rw"))
                        .collect(Collectors.toList());
                int total = targetRegions.size();

                log("Found " + regions.size() + " regions. Starting dump of " + total + " regions...");
                log("Progress: 0/" + total + " regions finished.");

                CompletableFuture<?>[] tasks = targetRegions.stream()
                        .map(region -> CompletableFuture.runAsync(() -> {
                            try {
                                dumpRegion(pid, region, outputFolder);
                            } catch (Exception e) {
                                log("Error dumping region: " + e.getMessage());
                            }
                            int current = completedCount.incrementAndGet();
                            log("Progress: " + current + "/" + total + " regions finished.", true);
                        }, executor))
                        .toArray(CompletableFuture[]::new);

                CompletableFuture.allOf(tasks).join();
                log("Memory extracted");

                executor.shutdown();
                try {
                    if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                        executor.shutdownNow();
                    }
                } catch (InterruptedException e) {
                    executor.shutdownNow();
                    Thread.currentThread().interrupt();
                }

                repository.setDumping(false);
                selectedPid = null;
                selectedProcessName = null;
                runOnUiThread(() -> {
                    // Unlock the selector so another process can be chosen.
                    if (chooserFragment == null) enableProcessChooser();
                    else chooserFragment.setSelectorEnabled(true);
                    binding.btnDownload.setEnabled(false);
                    binding.btnDownload.setAlpha(0.4f);
                });
            });
        }
    }

    private void dumpRegion(int pid, MemoryRegion region, String folder) {
        long size = region.end - region.start;
        String filename = String.format("%s/%d_%x_%s.bin", folder, pid, region.start, cleanLabel(region.label));
        // bs=65536 with iflag=skip_bytes,count_bytes: skip/count interpreted as bytes regardless of block size
        // much faster than bs=1 and handles large regions correctly
        String command = String.format(
                "dd if=/proc/%d/mem of='%s' bs=65536 skip=%d count=%d iflag=skip_bytes,count_bytes",
                pid, filename, region.start, size);
        String result = runSuCommand(command);
        if (result == null) {
            log("Failed to dump region 0x" + Long.toHexString(region.start));
        }
    }

    private List<MemoryRegion> getProcessMaps(int pid) {
        List<MemoryRegion> list = new ArrayList<>();
        String output = runSuCommand("cat /proc/" + pid + "/maps");
        if (output == null) return list;
        for (String line : output.split("\n")) {
            try {
                String[] parts = line.trim().split("\\s+");
                String[] addresses = parts[0].split("-");
                MemoryRegion r = new MemoryRegion();
                r.start = Long.parseLong(addresses[0], 16);
                r.end = Long.parseLong(addresses[1], 16);
                r.perms = parts[1];
                r.label = (parts.length > 5) ? parts[5] : "[anon]";
                list.add(r);
            } catch (Exception ignored) {}
        }
        return list;
    }

    private String cleanLabel(String label) {
        return label.replaceAll("[^a-zA-Z0-9.-]", "_");
    }

    private String runSuCommand(String cmd) {
        StringBuilder output = new StringBuilder();
        Process p = null;
        try {
            p = Runtime.getRuntime().exec("su");
            try (DataOutputStream os = new DataOutputStream(p.getOutputStream());
                 BufferedReader is = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                os.writeBytes(cmd + "\n");
                os.writeBytes("exit\n");
                os.flush();
                String line;
                while ((line = is.readLine()) != null) output.append(line).append("\n");
            }
            p.waitFor();
        } catch (Exception e) {
            log("Root command failed: " + cmd + "\n" + e);
            return null;
        } finally {
            if (p != null) p.destroyForcibly();
        }
        return output.toString();
    }
}
