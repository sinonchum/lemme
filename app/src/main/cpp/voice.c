#include <jni.h>
#include <stdlib.h>
#include <string.h>
#include "pico/picoapi.h"

JNIEXPORT jbyteArray JNICALL Java_app_cijing_speech_Pico_render(
        JNIEnv *env, jobject self, jstring ta, jstring sg, jstring text) {
    const int size = 4000000, limit = 32000 * 20;
    void *arena = malloc(size);
    unsigned char *pcm = malloc(limit);
    pico_System system = NULL;
    pico_Engine engine = NULL;
    pico_Resource resources[2] = {NULL, NULL};
    const pico_Char *voice = (const pico_Char *)"lemme";
    jbyteArray result = NULL;
    if (!arena || !pcm || pico_initialize(arena, size, &system)) goto end;
    if (pico_createVoiceDefinition(system, voice)) goto end;
    for (int i = 0; i < 2; ++i) {
        jstring file = i ? sg : ta;
        const char *path = (*env)->GetStringUTFChars(env, file, NULL);
        if (!path) goto end;
        int rc = pico_loadResource(system, (const pico_Char *)path, &resources[i]);
        (*env)->ReleaseStringUTFChars(env, file, path);
        pico_Char name[256];
        if (rc || pico_getResourceName(system, resources[i], (char *)name) ||
            pico_addResourceToVoiceDefinition(system, voice, name)) goto end;
    }
    if (pico_newEngine(system, voice, &engine)) goto end;
    const char *input = (*env)->GetStringUTFChars(env, text, NULL);
    if (!input) goto end;
    short sent = 0;
    int len = strlen(input) + 1;
    int rc = pico_putTextUtf8(engine, (const pico_Char *)input, len, &sent);
    (*env)->ReleaseStringUTFChars(env, text, input);
    if (rc || sent != len) goto end;
    int total = 0;
    for (int i = 0; i < 100000 && total <= limit - 4096; ++i) {
        short n = 0, type = 0;
        int status = pico_getData(engine, pcm + total, 4096, &n, &type);
        if (n < 0 || n > 4096) break;
        total += n;
        if (status == PICO_STEP_IDLE && total > 0) {
            result = (*env)->NewByteArray(env, total);
            if (result) (*env)->SetByteArrayRegion(env, result, 0, total, (jbyte *)pcm);
            break;
        }
        if (status != PICO_STEP_BUSY) break;
    }
end:
    if (engine) pico_disposeEngine(system, &engine);
    if (system) pico_terminate(&system);
    free(pcm);
    free(arena);
    return result;
}
