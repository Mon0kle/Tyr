package com.monokle.tyr.ui.accessibility;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

import com.monokle.tyr.R;
import com.monokle.tyr.Utils;
import com.monokle.tyr.base.TyrActivity;
import com.monokle.tyr.databinding.FragmentStartPageAccessibilityBinding;
import com.monokle.tyr.ui.accessibility.fragment.AccessibilityFragment;
import com.monokle.tyr.ui.chooser.fragment.AppChooserFragment;

public class AccessibilityActivity extends TyrActivity {

    private FragmentStartPageAccessibilityBinding binding;
    private AppChooserFragment chooserFragment;
    private boolean sentToSettings = false;
    private boolean wasPaused = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = FragmentStartPageAccessibilityBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (!isAccessibilityServiceEnabled()) {
            if (Utils.getBool(this, "isrooted", false)) {
                Utils.enableAccessibilityRooted(this);
            } else {
                Toast.makeText(this, getString(R.string.accessibility_enable_service_toast), Toast.LENGTH_SHORT).show();
                sentToSettings = true;
                Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
            }
        }

        getSupportFragmentManager().setFragmentResultListener("chooser_result", this, (requestKey, bundle) -> {
            String packageName = bundle.getString("selected_id");
            getSharedPreferences("monitoring_app", MODE_PRIVATE)
                    .edit().putString("selected_app_package", packageName).apply();
            switchToAccessibilityFragment();
        });

        binding.btnBack.setOnClickListener(v -> finish());
        enableAppChooser();

        showInfoDialogIfNeeded(
                "never_show_accessibility",
                getString(R.string.accessibility_dialog_body)
        );
    }

    @Override
    protected void onPause() {
        super.onPause();
        wasPaused = true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sentToSettings && wasPaused && !isAccessibilityServiceEnabled()) {
            finish();
        }
    }

    private void enableAppChooser() {
        chooserFragment = new AppChooserFragment();
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.app_chooser_container, chooserFragment)
                .commit();
    }

    private boolean isAccessibilityServiceEnabled() {
        String enabled = Settings.Secure.getString(
                getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return enabled != null && enabled.contains(getPackageName());
    }

    private void switchToAccessibilityFragment() {
        // Keep the header (chevron + title + description) visible on the logging page.
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.app_chooser_container, new AccessibilityFragment())
                .commit();
    }
}
