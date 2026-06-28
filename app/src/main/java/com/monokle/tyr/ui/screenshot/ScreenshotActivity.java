package com.monokle.tyr.ui.screenshot;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

import com.monokle.tyr.R;
import com.monokle.tyr.base.TyrActivity;
import com.monokle.tyr.databinding.FragmentScreenshotBinding;
import com.monokle.tyr.service.ScreenCaptureService;

public class ScreenshotActivity extends TyrActivity {

    private FragmentScreenshotBinding binding;
    private MediaProjectionManager projectionManager;

    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                launchMediaProjection();
            });

    private final ActivityResultLauncher<Intent> mediaProjectionLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent serviceIntent = new Intent(this, ScreenCaptureService.class);
                    serviceIntent.putExtra("RESULT_CODE", result.getResultCode());
                    serviceIntent.putExtra("DATA_INTENT", result.getData());
                    startForegroundService(serviceIntent);
                    Toast.makeText(this, getString(R.string.screenshot_service_started_toast), Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = FragmentScreenshotBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        projectionManager = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnStartService.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                            != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            } else {
                launchMediaProjection();
            }
        });

        CaptureRepository.getInstance().getServiceRunning().observe(this, running ->
                binding.btnStartService.setVisibility(running ? View.GONE : View.VISIBLE));

        CaptureRepository.getInstance().getCapturedBitmap().observe(this, bitmap -> {
            if (bitmap != null) {
                binding.lastCapturePreview.post(() -> {
                    binding.lastCapturePreview.setImageBitmap(bitmap);
                    binding.textNoData.setVisibility(View.GONE);
                    binding.lastCapturePreview.invalidate();
                });
            }
        });

        showInfoDialogIfNeeded(
                "never_show_screenshot",
                getString(R.string.screenshot_dialog_body)
        );
    }

    private void launchMediaProjection() {
        mediaProjectionLauncher.launch(projectionManager.createScreenCaptureIntent());
    }
}
