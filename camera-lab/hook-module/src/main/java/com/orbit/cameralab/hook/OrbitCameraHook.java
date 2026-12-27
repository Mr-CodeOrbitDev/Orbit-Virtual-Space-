package com.orbit.cameralab.hook;

import android.hardware.Camera;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * Test-only Camera1 callback substitution.
 *
 * Deliberately restricted to Orbit's own demo package. This does not replace
 * Surface preview, Camera2, CameraX, or the system camera provider.
 */
@SuppressWarnings("deprecation")
public final class OrbitCameraHook implements IXposedHookLoadPackage {
    private static final String ALLOWED_PACKAGE = "com.orbit.cameralab";
    private static final String TAG = "[OrbitCameraLab] ";

    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!ALLOWED_PACKAGE.equals(lpparam.packageName)) return;

        XposedBridge.log(TAG + "loaded in authorized Orbit Camera Lab demo process");
        hookCallbackSetter("setPreviewCallback");
        hookCallbackSetter("setOneShotPreviewCallback");
        hookCallbackSetter("setPreviewCallbackWithBuffer");
    }

    private void hookCallbackSetter(String methodName) {
        XposedBridge.hookAllMethods(Camera.class, methodName, new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam param) {
                if (param.args == null || param.args.length == 0) return;
                Object callback = param.args[0];
                if (!(callback instanceof Camera.PreviewCallback)) return;
                if (callback instanceof SyntheticPreviewCallback) return;
                param.args[0] = new SyntheticPreviewCallback((Camera.PreviewCallback) callback);
                XposedBridge.log(TAG + "wrapped Camera1 " + methodName + " callback");
            }
        });
    }

    private static final class SyntheticPreviewCallback implements Camera.PreviewCallback {
        private final Camera.PreviewCallback downstream;
        private long frameNumber;

        SyntheticPreviewCallback(Camera.PreviewCallback downstream) {
            this.downstream = downstream;
        }

        @Override public void onPreviewFrame(byte[] ignoredCameraFrame, Camera camera) {
            byte[] generated = makeNv21(camera, frameNumber++);
            downstream.onPreviewFrame(generated != null ? generated : ignoredCameraFrame, camera);
        }
    }

    private static byte[] makeNv21(Camera camera, long frameNumber) {
        try {
            Camera.Size size = camera.getParameters().getPreviewSize();
            if (size == null || size.width <= 0 || size.height <= 0) return null;
            final int width = size.width;
            final int height = size.height;
            final int ySize = width * height;
            byte[] out = new byte[ySize + ySize / 2];
            // SMPTE-like, clearly synthetic color bars: white, yellow, cyan,
            // green, magenta, red, blue, and black.
            final int[] rgb = {
                0xFFFFFF, 0xFFFF00, 0x00FFFF, 0x00FF00,
                0xFF00FF, 0xFF0000, 0x0000FF, 0x000000
            };
            int shift = (int) ((frameNumber / 20) % rgb.length);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int bar = Math.min(7, (x * 8) / width);
                    int color = rgb[(bar + shift) % rgb.length];
                    int r = (color >> 16) & 0xff;
                    int g = (color >> 8) & 0xff;
                    int b = color & 0xff;
                    int yy = clamp(((66 * r + 129 * g + 25 * b + 128) >> 8) + 16);
                    out[y * width + x] = (byte) yy;
                }
            }
            for (int y = 0; y < height; y += 2) {
                for (int x = 0; x < width; x += 2) {
                    int bar = Math.min(7, (x * 8) / width);
                    int color = rgb[(bar + shift) % rgb.length];
                    int r = (color >> 16) & 0xff;
                    int g = (color >> 8) & 0xff;
                    int b = color & 0xff;
                    int u = clamp(((-38 * r - 74 * g + 112 * b + 128) >> 8) + 128);
                    int v = clamp(((112 * r - 94 * g - 18 * b + 128) >> 8) + 128);
                    int uv = ySize + (y / 2) * width + x;
                    if (uv + 1 < out.length) {
                        out[uv] = (byte) v;     // NV21 stores V then U
                        out[uv + 1] = (byte) u;
                    }
                }
            }
            return out;
        } catch (Throwable error) {
            XposedBridge.log(TAG + "frame generation failed: " + error);
            return null;
        }
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }
}
