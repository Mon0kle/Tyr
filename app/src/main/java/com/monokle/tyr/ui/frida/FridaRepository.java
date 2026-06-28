package com.monokle.tyr.ui.frida;

import com.monokle.tyr.ui.log.BaseLogRepository;

public class FridaRepository extends BaseLogRepository {

    private static FridaRepository instance;
    private volatile boolean isDownloading = false;

    public static synchronized FridaRepository getInstance() {
        if (instance == null) instance = new FridaRepository();
        return instance;
    }

    public boolean isDownloading() {
        return isDownloading;
    }

    public void setDownloading(boolean downloading) {
        isDownloading = downloading;
    }
}
