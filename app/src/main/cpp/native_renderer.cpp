#include <jni.h>
#include <string>
#include <EGL/egl.h>
#include <GLES3/gl3.h>

// Native capability probe. A production renderer should own an EGL context,
// decode frames to a SurfaceTexture, and release all EGL resources on its GL thread.
extern "C"
JNIEXPORT jstring JNICALL
Java_com_virtualspace_media_NativeBridge_glVersion(JNIEnv* env, jobject) {
    const char* version = reinterpret_cast<const char*>(glGetString(GL_VERSION));
    if (version == nullptr) version = "OpenGL ES context not current";
    return env->NewStringUTF(version);
}
