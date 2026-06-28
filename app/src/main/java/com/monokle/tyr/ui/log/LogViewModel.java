package com.monokle.tyr.ui.log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class LogViewModel extends ViewModel {
    private final MutableLiveData<List<String>> logs = new MutableLiveData<>(new CopyOnWriteArrayList<>());
    public LiveData<List<String>> getLogs() {
        return logs;
    }

    public void setLogs(List<String> newLogs) {
        logs.postValue(newLogs);
    }

    public void appendLog(String message) {
        List<String> currentLogs = logs.getValue();
        if (currentLogs != null) {
            currentLogs.add("-" +message);
            logs.postValue(currentLogs);
        }
    }

    public void replaceLastLog(String message) {
        List<String> currentLogs = logs.getValue();
        if (currentLogs != null && !currentLogs.isEmpty()) {
            // Replace ONLY the last index
            currentLogs.set(currentLogs.size() - 1, "-"+message);
            logs.postValue(currentLogs);
        } else {
            // If list is empty, just add it
            appendLog(message);
        }
    }
}