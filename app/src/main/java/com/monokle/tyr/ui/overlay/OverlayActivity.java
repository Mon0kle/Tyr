package com.monokle.tyr.ui.overlay;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.monokle.tyr.R;
import com.monokle.tyr.Utils;
import com.monokle.tyr.base.TyrActivity;
import com.monokle.tyr.databinding.FragmentOverlayBinding;
import com.monokle.tyr.service.OverlayService;

public class OverlayActivity extends TyrActivity {

    private FragmentOverlayBinding binding;

    private final ActivityResultLauncher<Intent> overlayPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (Settings.canDrawOverlays(this)) {
                    startOverlay();
                } else {
                    Toast.makeText(this, getString(R.string.overlay_permission_denied_toast), Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = FragmentOverlayBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnLaunchOverlay.setOnClickListener(v -> startOverlay());

        showInfoDialogIfNeeded(
                "never_show_overlay",
                getString(R.string.overlay_dialog_body)
        );
    }

    private void startOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            if (Utils.isDeviceRooted(this)) {
                Utils.enableOverlayRooted(this);
            } else {
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                overlayPermissionLauncher.launch(intent);
                return;
            }
        }
        if (Settings.canDrawOverlays(this)) {
            startService(new Intent(this, OverlayService.class));
        }
    }
}
