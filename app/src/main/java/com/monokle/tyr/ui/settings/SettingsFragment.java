package com.monokle.tyr.ui.settings;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.monokle.tyr.R;
import com.monokle.tyr.Utils;
import com.monokle.tyr.databinding.FragmentSettingsBinding;

import java.io.BufferedReader;
import java.io.InputStreamReader;

public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.rowGithub.setOnClickListener(v ->
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/Mon0kle"))));

        binding.rowResetDialogs.setOnClickListener(v -> {
            requireContext()
                    .getSharedPreferences("tyr_dialogs", Context.MODE_PRIVATE)
                    .edit().clear().apply();
            Toast.makeText(requireContext(), R.string.settings_reset_dialogs_toast, Toast.LENGTH_SHORT).show();
        });

        populateSystemInfo();
    }

    private void populateSystemInfo() {
        try {
            String version = requireContext().getPackageManager()
                    .getPackageInfo(requireContext().getPackageName(), 0).versionName;
            binding.tvAppVersion.setText(version);
        } catch (Exception ignored) {}

        boolean isRooted = Utils.getBool(requireContext(), "isrooted", false);
        binding.tvRootStatus.setText(isRooted ? R.string.settings_status_rooted : R.string.settings_status_not_rooted);

        binding.tvAndroidVersion.setText(Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")");

        String manufacturer = Build.MANUFACTURER.substring(0, 1).toUpperCase()
                + Build.MANUFACTURER.substring(1).toLowerCase();
        binding.tvDevice.setText(manufacturer + " " + Build.MODEL);

        binding.tvCpuArch.setText(Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "Unknown");

        String selinux = readSelinuxStatus();
        binding.tvSelinux.setText(selinux);
    }

    private String readSelinuxStatus() {
        try {
            Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", "getenforce"});
            BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String val = reader.readLine();
            reader.close();
            p.waitFor();
            if (val != null) return val.trim();
        } catch (Exception ignored) {}
        return getString(R.string.settings_status_unknown);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
