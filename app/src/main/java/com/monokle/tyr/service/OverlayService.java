package com.monokle.tyr.service;

import android.annotation.SuppressLint;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;

import com.monokle.tyr.R;

public class OverlayService extends Service {

    private WindowManager windowManager;
    private View bubbleView;
    private View closeView;
    private ImageView suppressView;
    private Context context;

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public void onCreate() {
        super.onCreate();
        context = getApplicationContext();

        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);

        bubbleView = LayoutInflater.from(this).inflate(R.layout.overlay_layout, null);
        closeView = LayoutInflater.from(this).inflate(R.layout.overlay_suppress, null);
        suppressView = closeView.findViewById(R.id.suppressView);

        final WindowManager.LayoutParams bubbleParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ?
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY :
                        WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT
        );

        bubbleParams.gravity = Gravity.TOP | Gravity.START;
        bubbleParams.x = 100;
        bubbleParams.y = 300;

        final WindowManager.LayoutParams closeParams = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ?
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY :
                        WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
        );

        closeParams.gravity = Gravity.BOTTOM;

        windowManager.addView(closeView, closeParams);
        suppressView.setVisibility(View.GONE);

        windowManager.addView(bubbleView, bubbleParams);

        TextView bubble = bubbleView.findViewById(R.id.bubble_icon);

        bubble.setOnTouchListener(new View.OnTouchListener() {
            int initialX, initialY;
            float initialTouchX, initialTouchY;
            boolean isClick = false;

            @Override
            public boolean onTouch(View view, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        initialX = bubbleParams.x;
                        initialY = bubbleParams.y;
                        initialTouchX = event.getRawX();
                        initialTouchY = event.getRawY();
                        isClick = true;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) Math.abs(event.getRawX() - initialTouchX);
                        int dy = (int) Math.abs(event.getRawY() - initialTouchY);
                        if (dx > 10 || dy > 10) {
                            isClick = false;
                            suppressView.setVisibility(View.VISIBLE);
                        }
                        bubbleParams.x = initialX + (int) (event.getRawX() - initialTouchX);
                        bubbleParams.y = initialY + (int) (event.getRawY() - initialTouchY);
                        windowManager.updateViewLayout(bubbleView, bubbleParams);
                        return true;

                    case MotionEvent.ACTION_UP:
                        suppressView.setVisibility(View.GONE);

                        int[] bubbleLocation = new int[2];
                        int[] suppressLocation = new int[2];
                        bubbleView.getLocationOnScreen(bubbleLocation);
                        suppressView.getLocationOnScreen(suppressLocation);

                        Rect bubbleRect = new Rect(
                                bubbleLocation[0], bubbleLocation[1],
                                bubbleLocation[0] + bubbleView.getWidth(),
                                bubbleLocation[1] + bubbleView.getHeight()
                        );

                        Rect suppressRect = new Rect(
                                suppressLocation[0], suppressLocation[1],
                                suppressLocation[0] + suppressView.getWidth(),
                                suppressLocation[1] + suppressView.getHeight()
                        );

                        if (Rect.intersects(bubbleRect, suppressRect)) {
                            stopSelf();
                        } else if (isClick) {
                            showCustomToast("If this message appears, the app is likely vulnerable to overlay attacks.");
                        }
                        return true;
                }
                return false;
            }
        });
    }

    private void showCustomToast(String message) {
        LayoutInflater inflater = LayoutInflater.from(context);
        View toastView = inflater.inflate(R.layout.fake_toast, null);

        TextView text = toastView.findViewById(R.id.toast_text);
        text.setText(message);

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ?
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY :
                        WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
        );

        params.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        params.y = 150;

        windowManager.addView(toastView, params);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            try {
                windowManager.removeView(toastView);
            } catch (Exception ignored) {}
        }, 5000);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (bubbleView != null) windowManager.removeView(bubbleView);
        if (closeView != null) windowManager.removeView(closeView);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
