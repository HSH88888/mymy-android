/* Java(com.hsh.mytape.NativeEngine) ↔ Rust(mytape_engine) 다리.
 * 글자는 모두 UTF-16 으로 넘긴다 — 한글·이모지가 깨지지 않는다. */
#include <jni.h>
#include <stdint.h>
#include "mytape_engine.h"

JNIEXPORT jstring JNICALL
Java_com_hsh_mytape_NativeEngine_refine(JNIEnv *env, jclass cls, jstring text) {
    (void) cls;
    if (text == NULL) return NULL;
    jsize n = (*env)->GetStringLength(env, text);
    const jchar *in = (*env)->GetStringChars(env, text, NULL);
    if (in == NULL) return NULL;
    int32_t out_len = 0;
    uint16_t *out = mytape_refine16((const uint16_t *) in, (int32_t) n, &out_len);
    (*env)->ReleaseStringChars(env, text, in);
    if (out == NULL) return NULL;
    jstring result = (*env)->NewString(env, (const jchar *) out, (jsize) out_len);
    mytape_free16(out, out_len);
    return result;
}

JNIEXPORT jint JNICALL
Java_com_hsh_mytape_NativeEngine_pick(JNIEnv *env, jclass cls, jstring packed, jstring query) {
    (void) cls;
    if (packed == NULL) return -1;
    jsize n = (*env)->GetStringLength(env, packed);
    const jchar *in = (*env)->GetStringChars(env, packed, NULL);
    if (in == NULL) return -1;
    int32_t pos = -1;
    if (query != NULL) {
        jsize qn = (*env)->GetStringLength(env, query);
        const jchar *q = (*env)->GetStringChars(env, query, NULL);
        if (q != NULL) {
            pos = mytape_pick_query16((const uint16_t *) in, (int32_t) n,
                                      (const uint16_t *) q, (int32_t) qn);
            (*env)->ReleaseStringChars(env, query, q);
        } else {
            pos = mytape_pick16((const uint16_t *) in, (int32_t) n);
        }
    } else {
        pos = mytape_pick16((const uint16_t *) in, (int32_t) n);
    }
    (*env)->ReleaseStringChars(env, packed, in);
    return (jint) pos;
}

JNIEXPORT jint JNICALL
Java_com_hsh_mytape_NativeEngine_version(JNIEnv *env, jclass cls) {
    (void) env;
    (void) cls;
    return (jint) mytape_version();
}

/* 데크 두뇌: 사건 한 줄 → 할 일 여러 줄 */
JNIEXPORT jstring JNICALL
Java_com_hsh_mytape_NativeEngine_deck(JNIEnv *env, jclass cls, jstring line) {
    (void) cls;
    if (line == NULL) return (*env)->NewStringUTF(env, "");
    jsize n = (*env)->GetStringLength(env, line);
    const jchar *in = (*env)->GetStringChars(env, line, NULL);
    if (in == NULL) return (*env)->NewStringUTF(env, "");
    int32_t out_len = 0;
    uint16_t *out = mytape_deck16((const uint16_t *) in, (int32_t) n, &out_len);
    (*env)->ReleaseStringChars(env, line, in);
    if (out == NULL) return (*env)->NewStringUTF(env, "");
    jstring result = (*env)->NewString(env, (const jchar *) out, (jsize) out_len);
    mytape_free16(out, out_len);
    return result;
}
