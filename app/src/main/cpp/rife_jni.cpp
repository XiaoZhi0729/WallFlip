// JNI bridge for RIFE frame interpolation (NCNN + Vulkan)

#include <jni.h>
#include <android/asset_manager.h>
#include <android/asset_manager_jni.h>
#include <android/bitmap.h>
#include <android/log.h>
#include <cstring>
#include <string>

#include "gpu.h"
#include "rife.h"

#define TAG "RifeJNI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

static void rgba2rgb(const unsigned char* rgba, unsigned char* rgb, int w, int h) {
    const int total = w * h;
    for (int i = 0; i < total; i++) {
        rgb[0] = rgba[0];
        rgb[1] = rgba[1];
        rgb[2] = rgba[2];
        rgb += 3;
        rgba += 4;
    }
}

static void rgb2rgba(const unsigned char* rgb, unsigned char* rgba, int w, int h) {
    const int total = w * h;
    for (int i = 0; i < total; i++) {
        rgba[0] = rgb[0];
        rgba[1] = rgb[1];
        rgba[2] = rgb[2];
        rgba[3] = 255;
        rgba += 4;
        rgb += 3;
    }
}

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_xz_wallflip_domain_livewallpaper_rife_RifeInterpolator_nativeInit(
        JNIEnv* env, jobject /*thiz*/, jobject assetManager, jboolean useGpu) {

    AAssetManager* mgr = AAssetManager_fromJava(env, assetManager);
    if (!mgr) {
        LOGE("AAssetManager_fromJava returned null");
        return 0;
    }

    std::string dir("rife-v4.25");

    int gpuid = -1;
    if (useGpu) {
        if (ncnn::create_gpu_instance() != 0) {
            LOGE("create_gpu_instance failed, falling back to CPU");
        } else {
            int gpuCount = ncnn::get_gpu_count();
            if (gpuCount > 0) {
                gpuid = 0;
            } else {
                LOGE("no Vulkan GPU found, falling back to CPU");
                ncnn::destroy_gpu_instance();
            }
        }
    }

    RIFE* rife = new RIFE(
            gpuid,
            /*tta_mode*/ false,
            /*tta_temporal_mode*/ false,
            /*uhd_mode*/ false,
            /*num_threads*/ 4,
            /*rife_v2*/ false,
            /*rife_v4*/ true);

    int ret = rife->load(mgr, dir);
    if (ret != 0) {
        LOGE("RIFE::load failed ret=%d dir=%s", ret, dir.c_str());
        delete rife;
        if (gpuid != -1) ncnn::destroy_gpu_instance();
        return 0;
    }

    LOGI("RIFE init ok: gpuid=%d dir=%s", gpuid, dir.c_str());
    return reinterpret_cast<jlong>(rife);
}

JNIEXPORT jboolean JNICALL
Java_com_xz_wallflip_domain_livewallpaper_rife_RifeInterpolator_nativeInterpolate(
        JNIEnv* env, jobject /*thiz*/, jlong handle,
        jobject prevBitmap, jobject curBitmap, jfloat timestep, jobject outBitmap) {

    RIFE* rife = reinterpret_cast<RIFE*>(handle);
    if (!rife) return JNI_FALSE;

    AndroidBitmapInfo info0;
    if (AndroidBitmap_getInfo(env, prevBitmap, &info0) != ANDROID_BITMAP_RESULT_SUCCESS) {
        LOGE("getInfo prev failed");
        return JNI_FALSE;
    }

    const int w = info0.width;
    const int h = info0.height;

    void* pixels0 = nullptr;
    void* pixels1 = nullptr;
    void* pixelsOut = nullptr;

    if (AndroidBitmap_lockPixels(env, prevBitmap, &pixels0) != ANDROID_BITMAP_RESULT_SUCCESS ||
        AndroidBitmap_lockPixels(env, curBitmap, &pixels1) != ANDROID_BITMAP_RESULT_SUCCESS ||
        AndroidBitmap_lockPixels(env, outBitmap, &pixelsOut) != ANDROID_BITMAP_RESULT_SUCCESS) {
        LOGE("lock pixels failed");
        AndroidBitmap_unlockPixels(env, prevBitmap);
        AndroidBitmap_unlockPixels(env, curBitmap);
        AndroidBitmap_unlockPixels(env, outBitmap);
        return JNI_FALSE;
    }

    // ARGB_8888 (RGBA in memory) -> packed RGB
    const int rgbSize = w * h * 3;
    unsigned char* rgb0 = new unsigned char[rgbSize];
    unsigned char* rgb1 = new unsigned char[rgbSize];
    rgba2rgb((const unsigned char*)pixels0, rgb0, w, h);
    rgba2rgb((const unsigned char*)pixels1, rgb1, w, h);

    ncnn::Mat in0(w, h, (void*)rgb0, (size_t)3, 3);
    ncnn::Mat in1(w, h, (void*)rgb1, (size_t)3, 3);
    ncnn::Mat out(w, h, (size_t)3, 3);

    int ret = rife->process(in0, in1, (float)timestep, out);

    if (ret == 0 && !out.empty()) {
        rgb2rgba((const unsigned char*)out.data, (unsigned char*)pixelsOut, w, h);
    }

    delete[] rgb0;
    delete[] rgb1;

    AndroidBitmap_unlockPixels(env, prevBitmap);
    AndroidBitmap_unlockPixels(env, curBitmap);
    AndroidBitmap_unlockPixels(env, outBitmap);

    return (ret == 0) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_xz_wallflip_domain_livewallpaper_rife_RifeInterpolator_nativeRelease(
        JNIEnv* /*env*/, jobject /*thiz*/, jlong handle) {

    RIFE* rife = reinterpret_cast<RIFE*>(handle);
    if (rife) {
        delete rife;
        ncnn::destroy_gpu_instance();
        LOGI("RIFE released");
    }
}

} // extern "C"
