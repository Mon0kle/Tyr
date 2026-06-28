package com.monokle.tyr.ui.log;

import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.concurrent.CopyOnWriteArrayList;

public abstract class BaseLogRepository {

    protected final MutableLiveData<CopyOnWriteArrayList<String>> logs =
            new MutableLiveData<>(new CopyOnWriteArrayList<>());

    public void appendLog(String message) {
        CopyOnWriteArrayList<String> current = logs.getValue();
        if (current != null) {
            current.add("-" + message);
            logs.postValue(current);
        }
    }

    public void replaceLastLog(String message) {
        CopyOnWriteArrayList<String> current = logs.getValue();
        if (current != null && !current.isEmpty()) {
            current.set(current.size() - 1, "-" + message);
            logs.postValue(current);
        } else {
            appendLog(message);
        }
    }

    public void clearLogs() {
        CopyOnWriteArrayList<String> empty = new CopyOnWriteArrayList<>();
        if (Looper.myLooper() == Looper.getMainLooper()) {
            logs.setValue(empty);
        } else {
            logs.postValue(empty);
        }
    }

    public LiveData<CopyOnWriteArrayList<String>> getLogs() {
        return logs;
    }
}
