// JNI bridge for the Automix loop mix renderer (native/loopmix/). Every call
// but render() is made while the mix is being set up; render() runs on the
// player's playback thread, inside its audio sink.
//
// Copyright (C) 2026 Kushagra Singh. GPL-3.0-or-later, with the rest of Chordly.
#include <jni.h>

#include <algorithm>
#include <new>

#include "loopmix/loop_mix_renderer.h"

using chordly::loopmix::Deck;
using chordly::loopmix::Envelope;
using chordly::loopmix::Renderer;

namespace {

Renderer* From(jlong handle) { return reinterpret_cast<Renderer*>(handle); }

Deck* DeckOf(jlong handle, jint index) {
  if (handle == 0 || index < 0 || index > 1) return nullptr;
  return &From(handle)->deck(index);
}

jsize Length(JNIEnv* env, jarray array) {
  return array == nullptr ? 0 : env->GetArrayLength(array);
}

}  // namespace

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_chordly_playback_loopmix_LoopMixRenderer_nativeCreate(JNIEnv*, jclass, jint sampleRate) {
  return reinterpret_cast<jlong>(new (std::nothrow) Renderer(sampleRate));
}

JNIEXPORT void JNICALL
Java_com_chordly_playback_loopmix_LoopMixRenderer_nativeDestroy(JNIEnv*, jclass, jlong handle) {
  delete From(handle);
}

JNIEXPORT void JNICALL
Java_com_chordly_playback_loopmix_LoopMixRenderer_nativeSetDeck(
    JNIEnv* env, jclass, jlong handle, jint index, jfloatArray left, jfloatArray right,
    jdouble regionStart, jlong loopStart, jlong loopEnd, jdouble releaseAt,
    jdoubleArray knotFrames, jdoubleArray knotPositions, jboolean runOn, jdouble stopAt,
    jdouble preroll, jfloat level) {
  Deck* deck = DeckOf(handle, index);
  if (deck == nullptr) return;
  const jsize frames = std::min(Length(env, left), Length(env, right));
  deck->left.resize(frames);
  deck->right.resize(frames);
  if (frames > 0) {
    env->GetFloatArrayRegion(left, 0, frames, deck->left.data());
    env->GetFloatArrayRegion(right, 0, frames, deck->right.data());
  }
  deck->regionStart = regionStart;
  deck->loopStart = loopStart;
  deck->loopEnd = loopEnd;
  deck->releaseAt = releaseAt;
  const jsize knots = std::min(Length(env, knotFrames), Length(env, knotPositions));
  deck->knotTimes.resize(knots);
  deck->knotPositions.resize(knots);
  if (knots > 0) {
    env->GetDoubleArrayRegion(knotFrames, 0, knots, deck->knotTimes.data());
    env->GetDoubleArrayRegion(knotPositions, 0, knots, deck->knotPositions.data());
  }
  deck->runOn = runOn;
  deck->stopAt = stopAt;
  deck->preroll = preroll;
  deck->level = level;
}

JNIEXPORT void JNICALL
Java_com_chordly_playback_loopmix_LoopMixRenderer_nativeSetEnvelope(
    JNIEnv* env, jclass, jlong handle, jint index, jint kind, jdoubleArray times, jfloatArray values,
    jboolean exponential) {
  Deck* deck = DeckOf(handle, index);
  if (deck == nullptr) return;
  Envelope* envelope = kind == 0 ? &deck->gain : kind == 1 ? &deck->lowDb : kind == 2 ? &deck->highPassHz : nullptr;
  if (envelope == nullptr) return;
  const jsize points = std::min(Length(env, times), Length(env, values));
  envelope->times.resize(points);
  envelope->values.resize(points);
  if (points > 0) {
    env->GetDoubleArrayRegion(times, 0, points, envelope->times.data());
    env->GetFloatArrayRegion(values, 0, points, envelope->values.data());
  }
  envelope->exponential = exponential;
}

JNIEXPORT void JNICALL
Java_com_chordly_playback_loopmix_LoopMixRenderer_nativePrepare(JNIEnv*, jclass, jlong handle) {
  if (handle != 0) From(handle)->prepare();
}

JNIEXPORT jlong JNICALL
Java_com_chordly_playback_loopmix_LoopMixRenderer_nativeFirstFrame(JNIEnv*, jclass, jlong handle) {
  return handle != 0 ? From(handle)->firstFrame() : 0;
}

JNIEXPORT void JNICALL
Java_com_chordly_playback_loopmix_LoopMixRenderer_nativeRender(
    JNIEnv* env, jclass, jlong handle, jlong frame, jfloatArray interleaved, jint offsetFrames, jint frames) {
  if (handle == 0 || interleaved == nullptr || frames <= 0 || offsetFrames < 0) return;
  // Long arithmetic: an Int product would wrap for large offsets.
  const jlong lastFrame = static_cast<jlong>(offsetFrames) + static_cast<jlong>(frames);
  const jlong required = 2LL * lastFrame;
  if (required > static_cast<jlong>(env->GetArrayLength(interleaved))) return;
  // Critical access: no copy of the block, and render() itself never calls back into Java.
  auto* samples = static_cast<jfloat*>(env->GetPrimitiveArrayCritical(interleaved, nullptr));
  if (samples == nullptr) return;
  From(handle)->render(frame, samples + 2LL * static_cast<jlong>(offsetFrames), frames);
  env->ReleasePrimitiveArrayCritical(interleaved, samples, 0);
}

JNIEXPORT void JNICALL
Java_com_chordly_playback_loopmix_LoopMixRenderer_nativeSetFadeOut(JNIEnv*, jclass, jlong handle, jint index,
                                                                        jdouble trackSeconds) {
  Deck* deck = DeckOf(handle, index);
  if (deck == nullptr) return;
  deck->fadeOutAt.store(trackSeconds < 0 ? -1.0
                                         : deck->releasedPositionOf(trackSeconds, From(handle)->sampleRate()));
}

JNIEXPORT jdouble JNICALL
Java_com_chordly_playback_loopmix_LoopMixRenderer_nativeHeard(JNIEnv*, jclass, jlong handle, jint index) {
  Deck* deck = DeckOf(handle, index);
  return deck != nullptr ? deck->heard.load() : 0.0;
}

}  // extern "C"
