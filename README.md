# VirtualSpace — Android media testing starter

এটি একটি non-root Android media-testing starter project। এটি APK ফাইল নির্বাচন করে metadata দেখায়,
নিজস্ব পরীক্ষামূলক অ্যাপে স্থানীয় ছবি/ভিডিওকে media source হিসেবে ব্যবহার করে এবং Media3 দিয়ে
ভিডিও প্লেব্যাক/লুপ/রোটেশন নিয়ন্ত্রণ করে।

## গুরুত্বপূর্ণ সীমাবদ্ধতা
- এটি VirtualApp/Parallel Space-এর পূর্ণ বিকল্প নয়; arbitrary third-party APK-কে নিরাপদে clone করে
  আলাদা Android UID/sandbox-এ চালায় না।
- Android-এর public SDK দিয়ে অন্য অ্যাপের `Camera`/`camera2` Binder বা Surface-এ গোপনে camera feed
  প্রতিস্থাপন করা যায় না। এই প্রকল্পে media source কেবল নিজের নিয়ন্ত্রিত test app-এ ব্যবহারের জন্য।
- APK import কেবল metadata inspection; APK execute/install/modify বা signature bypass করে না।
- Android 13–16-এ scoped storage এবং Photo Picker ব্যবহৃত হয়েছে।

## Build
1. Android Studio-তে এই ফোল্ডার Open করুন।
2. JDK 17 নির্বাচন করুন।
3. Gradle sync করুন।
4. `app` configuration দিয়ে Run করুন।

প্রয়োজনীয়: Android SDK 35+, NDK/CMake optional (native renderer scaffold)।

## Modules
- `MainActivity.kt`: Compose UI
- `ApkInspector.kt`: APK metadata inspection
- `MediaPicker.kt`: Photo Picker / SAF
- `MediaPreview.kt`: Media3 playback
- `NativeBridge.kt`: JNI interface
- `native_renderer.cpp`: OpenGL ES context/version probe (render pipeline scaffold)

নিজস্ব camera test app-এ বাস্তব camera output-এর বদলে selected media দেখাতে হলে test app-টির camera abstraction
নিজস্বভাবে `MediaSource` interface-এ যুক্ত করতে হবে। এটি অন্য অ্যাপের camera API intercept করে না।
