# Virtual camera media-source stage

Orbit now has a media decoder that converts a selected image or video frame into NV21 (YUV 4:2:0 semiplanar) bytes, the format commonly consumed by legacy Camera1 preview callbacks.

- VirtualCameraMediaSource.open(context, uri) opens a selected image/video.
- frameAt(positionMs, loop) returns dimensions, timestamp and NV21 bytes.
- Video frame positions wrap when looping is enabled.
- Odd bitmap dimensions are cropped to even dimensions for NV21 compatibility.

IMPORTANT BOUNDARY: this is the frame-source/format-conversion stage only. It does not yet inject frames into CodeOrbit-CAM's guest process. CodeOrbit-CAM's current VMPatch.cpp camera hook rewrites the package-name argument passed to Camera1 native_setup(); it does not replace camera preview buffers or the Camera HAL. A separate guest-process Camera1 hook and Android 16 compatibility validation are still required. Camera2/CameraX are not covered by this stage.
