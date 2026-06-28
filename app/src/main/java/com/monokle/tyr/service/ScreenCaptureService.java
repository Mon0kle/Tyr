package com.monokle.tyr.service;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.MediaStore;
import android.util.DisplayMetrics;
import android.util.Log;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;

import com.monokle.tyr.R;
import com.monokle.tyr.ui.screenshot.CaptureRepository;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;

public class ScreenCaptureService extends Service {
    private static final String CHANNEL_ID = "CaptureChannel";
    private MediaProjection mediaProjection;
    private VirtualDisplay virtualDisplay;
    private ImageReader imageReader;
    private MediaProjectionManager projectionManager;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent.getAction();

        if (action == null) {
            int resultCode = intent.getIntExtra("RESULT_CODE", Activity.RESULT_OK);
            Intent data = intent.getParcelableExtra("DATA_INTENT");
            CaptureRepository.getInstance().setServiceRunning(true);
            startForeground(1, createNotification());
            setupProjection(resultCode, data);
        } else if (action.equals("ACTION_CAPTURE")) {
            captureScreen();
        } else if (action.equals("ACTION_STOP")) {
            stopForeground(STOP_FOREGROUND_REMOVE);
            stopSelf();
            return START_NOT_STICKY;
        }

        return START_NOT_STICKY;
    }

    private void setupProjection(int resultCode, Intent data) {
        projectionManager = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        mediaProjection = projectionManager.getMediaProjection(resultCode, data);

        if (mediaProjection != null) {
            mediaProjection.registerCallback(new MediaProjection.Callback() {
                @Override
                public void onStop() {
                    super.onStop();
                    if (virtualDisplay != null) virtualDisplay.release();
                    if (imageReader != null) imageReader.close();
                    mediaProjection.unregisterCallback(this);
                    stopSelf();
                }
            }, new Handler(Looper.getMainLooper()));

            DisplayMetrics metrics = getResources().getDisplayMetrics();
            int width = metrics.widthPixels;
            int height = metrics.heightPixels;
            int density = metrics.densityDpi;

            imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2);

            virtualDisplay = mediaProjection.createVirtualDisplay("ScreenCapture",
                    width, height, density,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                    imageReader.getSurface(), null, null);
        }
    }

    @SuppressWarnings("deprecation")
    private void captureScreen() {
        try {
            sendBroadcast(new Intent(Intent.ACTION_CLOSE_SYSTEM_DIALOGS));
        } catch (Exception ignored) {
            // Restricted on Android 12+ — user must close the drawer manually
            Toast.makeText(getApplicationContext(), getString(R.string.capture_close_drawer_toast), Toast.LENGTH_SHORT).show();
        }
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Image image = imageReader.acquireLatestImage();
            if (image != null) {
                Bitmap bitmap = decodeImageToBitmap(image);
                if (bitmap != null) {
                    CaptureRepository.getInstance().updateBitmap(bitmap);
                    saveToGallery(bitmap);
                }
                image.close();
            }
        }, 3000);
    }

    private Bitmap decodeImageToBitmap(Image image) {
        Image.Plane[] planes = image.getPlanes();
        ByteBuffer buffer = planes[0].getBuffer();
        buffer.rewind();

        int width = image.getWidth();
        int height = image.getHeight();
        int pixelStride = planes[0].getPixelStride();
        int rowStride = planes[0].getRowStride();
        int rowPadding = rowStride - pixelStride * width;

        if (buffer.remaining() == 0) return null;

        Bitmap bitmap = Bitmap.createBitmap(
                width + rowPadding / pixelStride, height, Bitmap.Config.ARGB_8888);
        bitmap.copyPixelsFromBuffer(buffer);
        return Bitmap.createBitmap(bitmap, 0, 0, width, height);
    }

    private Notification createNotification() {
        Intent captureIntent = new Intent(this, ScreenCaptureService.class);
        captureIntent.setAction("ACTION_CAPTURE");
        PendingIntent capturePendingIntent = PendingIntent.getService(this, 0,
                captureIntent, PendingIntent.FLAG_IMMUTABLE);

        Intent stopIntent = new Intent(this, ScreenCaptureService.class);
        stopIntent.setAction("ACTION_STOP");
        PendingIntent stopPendingIntent = PendingIntent.getService(this, 1,
                stopIntent, PendingIntent.FLAG_IMMUTABLE);

        NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Capture", NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.notification_capture_title))
                .setContentText(getString(R.string.notification_capture_text))
                .setSmallIcon(R.drawable.ic_menu_camera)
                .addAction(android.R.drawable.ic_menu_camera, getString(R.string.notification_action_screenshot), capturePendingIntent)
                .addAction(android.R.drawable.ic_delete, getString(R.string.notification_action_quit), stopPendingIntent)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .build();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onDestroy() {
        CaptureRepository.getInstance().setServiceRunning(false);
        if (virtualDisplay != null) virtualDisplay.release();
        if (mediaProjection != null) mediaProjection.stop();
        super.onDestroy();
    }

    private void saveToGallery(Bitmap bitmap) {
        if (bitmap == null) return;

        String fileName = "TyrCapture_" + System.currentTimeMillis() + ".png";
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/TyrLab");

        ContentResolver resolver = getContentResolver();
        Uri imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);

        if (imageUri != null) {
            try (OutputStream outputStream = resolver.openOutputStream(imageUri)) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream);
                Log.d("TyrCapture", "Saved to: " + imageUri);
                new Handler(Looper.getMainLooper()).post(() ->
                        Toast.makeText(this, getString(R.string.capture_saved_toast), Toast.LENGTH_SHORT).show());
            } catch (IOException e) {
                Log.e("TyrCapture", "Failed to save image", e);
            }
        }
    }
}
