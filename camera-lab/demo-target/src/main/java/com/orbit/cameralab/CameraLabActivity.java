package com.orbit.cameralab;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.ImageFormat;
import android.hardware.Camera;
import android.os.Bundle;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

@SuppressWarnings("deprecation")
public final class CameraLabActivity extends Activity implements SurfaceHolder.Callback, Camera.PreviewCallback {
    private SurfaceView surfaceView;
    private TextView status;
    private ImageView callbackOutput;
    private Camera camera;
    private Bitmap frameBitmap;
    private int frameWidth;
    private int frameHeight;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(20, 24, 20, 20);
        root.setBackgroundColor(0xFF08111F);
        TextView title = new TextView(this);
        title.setText("ORBIT CAMERA LAB");
        title.setTextColor(0xFF46E8F5);
        title.setTextSize(20);
        title.setGravity(Gravity.CENTER);
        status = new TextView(this);
        status.setText("Camera1 callback test • Hook inactive or not yet detected");
        status.setTextColor(0xFFFFFFFF);
        status.setPadding(0, 16, 0, 16);
        surfaceView = new SurfaceView(this);
        callbackOutput = new ImageView(this);
        callbackOutput.setBackgroundColor(0xFF101827);
        callbackOutput.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1, -2));
        root.addView(status, new LinearLayout.LayoutParams(-1, -2));
        root.addView(surfaceView, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView outputTitle = new TextView(this);
        outputTitle.setText("CALLBACK FRAME OUTPUT");
        outputTitle.setTextColor(0xFF46E8F5);
        outputTitle.setPadding(0, 10, 0, 6);
        root.addView(outputTitle);
        root.addView(callbackOutput, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView note = new TextView(this);
        note.setText("Authorized test target only. When the LSPatch module is enabled for this app, callback frames are replaced with a visible synthetic color-bar pattern. Surface preview itself remains the physical camera feed.");
        note.setTextColor(0xFFB7C6D8);
        note.setTextSize(12);
        note.setPadding(0, 14, 0, 0);
        root.addView(note);
        setContentView(root);
        surfaceView.getHolder().addCallback(this);
    }

    @Override public void surfaceCreated(SurfaceHolder holder) { openCamera(holder); }
    @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        if (camera != null) {
            try { camera.stopPreview(); camera.setPreviewDisplay(holder); camera.startPreview(); }
            catch (Exception e) { status.setText("Preview restart failed: " + e.getMessage()); }
        }
    }
    @Override public void surfaceDestroyed(SurfaceHolder holder) { releaseCamera(); }

    private void openCamera(SurfaceHolder holder) {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, 71);
            status.setText("Grant camera permission, then reopen the lab.");
            return;
        }
        try {
            camera = Camera.open();
            Camera.Parameters p = camera.getParameters();
            Camera.Size size = p.getPreviewSize();
            frameWidth = size.width;
            frameHeight = size.height;
            if (p.getPreviewFormat() != ImageFormat.NV21) {
                p.setPreviewFormat(ImageFormat.NV21);
                camera.setParameters(p);
            }
            camera.setPreviewDisplay(holder);
            camera.setPreviewCallback(this);
            camera.startPreview();
            status.setText("Camera1 preview + callback active. Synthetic color bars indicate hook output.");
        } catch (Exception e) {
            status.setText("Camera unavailable: " + e.getMessage());
            releaseCamera();
        }
    }

    @Override public void onPreviewFrame(byte[] data, Camera source) {
        if (data == null || frameWidth <= 0 || frameHeight <= 0) return;
        int expected = frameWidth * frameHeight * 3 / 2;
        if (data.length < expected) return;
        int[] pixels = new int[frameWidth * frameHeight];
        int ySize = frameWidth * frameHeight;
        for (int y = 0; y < frameHeight; y++) {
            for (int x = 0; x < frameWidth; x++) {
                int yy = data[y * frameWidth + x] & 0xff;
                int uv = ySize + (y >> 1) * frameWidth + (x & ~1);
                int v = (data[uv] & 0xff) - 128;
                int u = (data[uv + 1] & 0xff) - 128;
                int c = Math.max(0, yy - 16);
                int r = clamp((298 * c + 409 * v + 128) >> 8);
                int g = clamp((298 * c - 100 * u - 208 * v + 128) >> 8);
                int b = clamp((298 * c + 516 * u + 128) >> 8);
                pixels[y * frameWidth + x] = 0xff000000 | (r << 16) | (g << 8) | b;
            }
        }
        runOnUiThread(() -> {
            if (frameBitmap == null || frameBitmap.getWidth() != frameWidth || frameBitmap.getHeight() != frameHeight)
                frameBitmap = Bitmap.createBitmap(frameWidth, frameHeight, Bitmap.Config.ARGB_8888);
            frameBitmap.setPixels(pixels, 0, frameWidth, 0, 0, frameWidth, frameHeight);
            callbackOutput.setImageBitmap(frameBitmap);
            status.setText("Callback received • " + frameWidth + "×" + frameHeight + " • inspect for synthetic color bars");
        });
    }

    private int clamp(int v) { return Math.max(0, Math.min(255, v)); }
    private void releaseCamera() {
        if (camera != null) {
            try { camera.setPreviewCallback(null); camera.stopPreview(); camera.release(); }
            catch (Exception ignored) { }
            camera = null;
        }
    }
    @Override protected void onPause() { super.onPause(); releaseCamera(); }
    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == 71 && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED)
            status.setText("Permission granted. Reopen Orbit Camera Lab to start.");
    }
}