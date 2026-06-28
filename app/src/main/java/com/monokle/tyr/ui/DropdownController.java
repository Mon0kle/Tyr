package com.monokle.tyr.ui;

import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;

import androidx.recyclerview.widget.RecyclerView;

public class DropdownController {

    private boolean isOpen = false;
    private View.OnTouchListener outsideTouchListener = null;

    private final View triggerButton;
    private final RecyclerView dropdownView;
    private final View chevronView;
    private final Window window;

    public DropdownController(View triggerButton, RecyclerView dropdownView, View chevronView, Window window) {
        this.triggerButton = triggerButton;
        this.dropdownView = dropdownView;
        this.chevronView = chevronView;
        this.window = window;
    }

    public void toggle(Runnable onOpen) {
        if (isOpen) close();
        else open(onOpen);
    }

    public void close() {
        dropdownView.setVisibility(View.GONE);
        chevronView.setRotation(0f);
        isOpen = false;
        unregisterTouchListener();
    }

    public void cleanup() {
        unregisterTouchListener();
    }

    private void open(Runnable onOpen) {
        onOpen.run();
        dropdownView.setVisibility(View.VISIBLE);
        chevronView.setRotation(180f);
        isOpen = true;
        registerTouchListener();
    }

    private void registerTouchListener() {
        outsideTouchListener = (v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                Rect dropdownRect = new Rect();
                dropdownView.getGlobalVisibleRect(dropdownRect);
                Rect buttonRect = new Rect();
                triggerButton.getGlobalVisibleRect(buttonRect);
                int x = (int) event.getRawX();
                int y = (int) event.getRawY();
                if (!dropdownRect.contains(x, y) && !buttonRect.contains(x, y)) {
                    close();
                }
            }
            return false;
        };
        window.getDecorView().setOnTouchListener(outsideTouchListener);
    }

    private void unregisterTouchListener() {
        if (outsideTouchListener != null) {
            window.getDecorView().setOnTouchListener(null);
            outsideTouchListener = null;
        }
    }
}
