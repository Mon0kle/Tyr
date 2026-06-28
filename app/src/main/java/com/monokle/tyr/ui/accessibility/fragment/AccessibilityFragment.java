package com.monokle.tyr.ui.accessibility.fragment;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.google.android.material.tabs.TabLayoutMediator;
import com.monokle.tyr.MainActivity;
import com.monokle.tyr.R;
import com.monokle.tyr.ui.accessibility.adapter.ViewPagerAdapter;
import com.monokle.tyr.databinding.FragmentAccessibilityBinding;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class AccessibilityFragment extends Fragment {

    private FragmentAccessibilityBinding binding;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {

        binding = FragmentAccessibilityBinding.inflate(inflater, container, false);
        View root = binding.getRoot();
        setupViewPager();
        setupButtons();

        return root;
    }

    private void setupButtons() {
        binding.stopLoggingButton.setOnClickListener(v -> stopLogging());
        binding.exportLogButton.setOnClickListener(v -> exportLog());
    }

    private void setupViewPager() {
        // Use 'this' because ViewPagerAdapter should take a Fragment
        // if it extends FragmentStateAdapter
        ViewPagerAdapter adapter = new ViewPagerAdapter(this);
        binding.viewPager.setAdapter(adapter);
        binding.viewPager.setOffscreenPageLimit(3);

        new TabLayoutMediator(binding.tabLayout, binding.viewPager, (tab, position) -> {
            switch (position) {
                case 0: tab.setText(getString(R.string.accessibility_tab_event)); break;
                case 1: tab.setText(getString(R.string.accessibility_tab_view_id)); break;
                case 2: tab.setText(getString(R.string.accessibility_tab_all_views)); break;
            }
        }).attach();
    }
    private void stopLogging() {
        if (getContext() == null) return;

        SharedPreferences preferences = getContext().getSharedPreferences("monitoring_app", 0);
        preferences.edit().remove("selected_app_package").apply();
        Toast.makeText(getContext(), getString(R.string.accessibility_logging_stopped_toast), Toast.LENGTH_SHORT).show();

        exportLog();

        File internalFolder = new File(getContext().getFilesDir(), "Accessibility");
        deleteRecursive(internalFolder);

        // Navigate back to Main
        Intent intent = new Intent(getActivity(), MainActivity.class);
        startActivity(intent);
    }

    private void exportLog() {
        if (getContext() == null) return;

        File internalFolder = new File(getContext().getFilesDir(), "Accessibility");
        File outputDir = getContext().getExternalFilesDir(null);
        if (outputDir == null) return;

        File outputZip = new File(outputDir, "exported_" + System.currentTimeMillis() + ".zip");

        try {
            zipDirectory(internalFolder, outputZip);
            Toast.makeText(getContext(), "Exported to: " + outputZip.getAbsolutePath(), Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(getContext(), getString(R.string.accessibility_export_failed_toast), Toast.LENGTH_SHORT).show();
        }
    }

    private boolean deleteRecursive(File file) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursive(child);
                }
            }
        }
        return file.delete();
    }

    // --- Zipping Utility Methods ---

    public static void zipDirectory(File folder, File zipFile) throws IOException {
        if (!folder.exists()) return;
        try (ZipOutputStream zos = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(zipFile)))) {
            zipFilesRecursively(folder, folder, zos);
        }
    }

    private static void zipFilesRecursively(File rootDir, File currentFile, ZipOutputStream zos) throws IOException {
        if (currentFile.isDirectory()) {
            File[] children = currentFile.listFiles();
            if (children != null) {
                for (File child : children) {
                    zipFilesRecursively(rootDir, child, zos);
                }
            }
        } else {
            String entryName = rootDir.toURI().relativize(currentFile.toURI()).getPath();
            ZipEntry entry = new ZipEntry(entryName);
            zos.putNextEntry(entry);

            try (BufferedInputStream bis = new BufferedInputStream(new FileInputStream(currentFile))) {
                byte[] buffer = new byte[4096];
                int count;
                while ((count = bis.read(buffer)) != -1) {
                    zos.write(buffer, 0, count);
                }
            }
            zos.closeEntry();
        }
    }
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}