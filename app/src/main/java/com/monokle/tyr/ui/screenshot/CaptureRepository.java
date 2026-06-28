package com.monokle.tyr.ui.screenshot;

import android.graphics.Bitmap;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

public class CaptureRepository {
    private static CaptureRepository instance;
    private final MutableLiveData<Bitmap> capturedBitmap = new MutableLiveData<>();
    private final MutableLiveData<Boolean> serviceRunning = new MutableLiveData<>(false);

    // Singleton Pattern to ensure one single "Data Bridge" for the whole app
    public static synchronized CaptureRepository getInstance() {
        if (instance == null) {
            instance = new CaptureRepository();
        }
        return instance;
    }

    // This is the method you need!
    public void updateBitmap(Bitmap bitmap) {
        // We use postValue() because the Service often works on a background thread.
        // This safely posts the task to the Main Thread for the UI to see.
        capturedBitmap.postValue(bitmap);
    }

    public LiveData<Bitmap> getCapturedBitmap() {
        return capturedBitmap;
    }

    public void setServiceRunning(boolean running) {
        serviceRunning.postValue(running);
    }

    public LiveData<Boolean> getServiceRunning() {
        return serviceRunning;
    }

    // Optional: Method to clear the capture
    public void clearCapture() {
        capturedBitmap.postValue(null);
    }
}