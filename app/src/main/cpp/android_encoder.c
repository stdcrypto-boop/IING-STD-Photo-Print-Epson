/* SPDX-License-Identifier: GPL-2.0-or-later */
#include <jni.h>
#include <stdint.h>
#include <stdlib.h>

int encoder_open(const char *, int, int, int, int);
int encoder_width(void), encoder_height(void), encoder_finish(void);
int encoder_start_page(int), encoder_end_page(int), encoder_rows(const unsigned char *, int);
void encoder_close(void);

#define JNI_METHOD(name) Java_com_iingstd_photoprint_EscprPrinter_##name

JNIEXPORT jint JNICALL JNI_METHOD(open)(JNIEnv *env, jclass cls, jstring path,
                                        jint paper, jint media, jint quality, jboolean mono) {
    const char *filename = (*env)->GetStringUTFChars(env, path, NULL);
    if (!filename) return -1;
    int result = encoder_open(filename, paper, media, quality, mono);
    (*env)->ReleaseStringUTFChars(env, path, filename);
    return result;
}

JNIEXPORT jint JNICALL JNI_METHOD(width)(JNIEnv *env, jclass cls) { return encoder_width(); }
JNIEXPORT jint JNICALL JNI_METHOD(height)(JNIEnv *env, jclass cls) { return encoder_height(); }
JNIEXPORT jint JNICALL JNI_METHOD(startPage)(JNIEnv *env, jclass cls, jint remaining) {
    return encoder_start_page(remaining);
}
JNIEXPORT jint JNICALL JNI_METHOD(endPage)(JNIEnv *env, jclass cls, jint remaining) {
    return encoder_end_page(remaining);
}
JNIEXPORT jint JNICALL JNI_METHOD(finish)(JNIEnv *env, jclass cls) { return encoder_finish(); }
JNIEXPORT void JNICALL JNI_METHOD(close)(JNIEnv *env, jclass cls) { encoder_close(); }

JNIEXPORT jint JNICALL JNI_METHOD(rows)(JNIEnv *env, jclass cls, jintArray argb, jint count) {
    int width = encoder_width();
    if (width < 1 || count < 1 || count > 32) return -1;
    int size = width * count;
    if ((*env)->GetArrayLength(env, argb) < size) return -1;
    unsigned char *rgb = malloc((size_t) size * 3);
    if (!rgb) return -1;
    jint *pixels = (*env)->GetIntArrayElements(env, argb, NULL);
    if (!pixels) {
        free(rgb);
        return -1;
    }
    for (int i = 0; i < size; i++) {
        uint32_t pixel = (uint32_t) pixels[i];
        rgb[i * 3] = (unsigned char)(pixel >> 16);
        rgb[i * 3 + 1] = (unsigned char)(pixel >> 8);
        rgb[i * 3 + 2] = (unsigned char)pixel;
    }
    (*env)->ReleaseIntArrayElements(env, argb, pixels, JNI_ABORT);
    int result = encoder_rows(rgb, count);
    free(rgb);
    return result;
}
