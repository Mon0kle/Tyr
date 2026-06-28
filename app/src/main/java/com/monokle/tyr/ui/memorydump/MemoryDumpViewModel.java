package com.monokle.tyr.ui.memorydump;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class MemoryDumpViewModel extends ViewModel {
    private volatile boolean isDumping = false;

    public boolean isDumping() {
        return isDumping;
    }

    public void setDumping(boolean dumping) {
        isDumping = dumping;
    }
}