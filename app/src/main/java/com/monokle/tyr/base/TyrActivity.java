package com.monokle.tyr.base;

import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.monokle.tyr.R;
import com.monokle.tyr.databinding.DialogInfoBinding;

public abstract class
TyrActivity extends AppCompatActivity {

    @Override
    protected void onPostCreate(@Nullable Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        View root = ((ViewGroup) getWindow().getDecorView()
                .findViewById(android.R.id.content)).getChildAt(0);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.statusBars());
                v.setPadding(0, bars.top, 0, 0);
                return insets;
            });
            ViewCompat.requestApplyInsets(root);
        }
    }

    protected void showInfoDialogIfNeeded(String prefKey, String body) {
        SharedPreferences prefs = getSharedPreferences("tyr_dialogs", MODE_PRIVATE);
        if (prefs.getBoolean(prefKey, false)) return;

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_info, null);
        DialogInfoBinding dialogBinding = DialogInfoBinding.bind(dialogView);
        dialogBinding.dialogInfoBody.setText(body);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(true)
                .create();

        dialogBinding.btnNeverShowAgain.setOnClickListener(v -> {
            prefs.edit().putBoolean(prefKey, true).apply();
            dialog.dismiss();
        });
        dialogBinding.btnClose.setOnClickListener(v -> dialog.dismiss());

        dialog.show();

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.78f);
            window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);

            // Darken the content behind the popup for readability.
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams params = window.getAttributes();
            params.dimAmount = 0.6f;

            // Blur the content behind the popup where the platform supports it (Android 12+).
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                params.setBlurBehindRadius(48);
            }
            window.setAttributes(params);
        }
    }
}
