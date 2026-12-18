/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */

#include <jni.h>
#include <jni_utils.h>
#include <libyuv.h>
#include <android/bitmap.h>
#include <climits>
#include <cstring>
#include <vector>
#include <vpx/vpx_encoder.h>
#include <vpx/vp8cx.h>

#include "bridge.h"

struct Vp9Encoder {
  vpx_codec_ctx_t color {};
  vpx_codec_ctx_t alpha {};
  bool hasColor = false;
  bool hasAlpha = false;
  vpx_image_t colorImage {};
  vpx_image_t alphaImage {};
  std::vector<uint8_t> straight;

  ~Vp9Encoder () {
    if (hasColor) {
      vpx_codec_destroy(&color);
    }
    if (hasAlpha) {
      vpx_codec_destroy(&alpha);
    }
    vpx_img_free(&colorImage);
    vpx_img_free(&alphaImage);
  }
};

static bool initEncoder (vpx_codec_ctx_t *codec, const vpx_codec_enc_cfg_t *config) {
  if (vpx_codec_enc_init(codec, vpx_codec_vp9_cx(), config, 0) != VPX_CODEC_OK) {
    return false;
  }
  if (vpx_codec_control(codec, VP8E_SET_CPUUSED, 5) != VPX_CODEC_OK ||
      vpx_codec_control(codec, VP8E_SET_CQ_LEVEL, 30) != VPX_CODEC_OK) {
    vpx_codec_destroy(codec);
    return false;
  }
  return true;
}

JNI_FUNC(jlong, createVp9Encoder, jint width, jint height, jint bitRate) {
  if (width <= 0 || height <= 0 || bitRate < 1000) {
    return 0;
  }
  vpx_codec_enc_cfg_t config;
  if (vpx_codec_enc_config_default(vpx_codec_vp9_cx(), &config, 0) != VPX_CODEC_OK) {
    return 0;
  }
  config.g_w = (unsigned int) width;
  config.g_h = (unsigned int) height;
  config.g_timebase = { 1, 1000 };
  // No hidden frames: WebM would need vp9_superframe to merge them, which isn't built
  config.g_lag_in_frames = 0;
  config.rc_end_usage = VPX_CQ;
  config.rc_target_bitrate = (unsigned int) bitRate / 1000;
  config.kf_mode = VPX_KF_DISABLED;
  config.kf_min_dist = config.kf_max_dist = INT_MAX;
  auto *encoder = new Vp9Encoder();
  encoder->hasColor = initEncoder(&encoder->color, &config);
  encoder->hasAlpha = encoder->hasColor && initEncoder(&encoder->alpha, &config);
  const unsigned int align = 16;
  if (!encoder->hasAlpha ||
      !vpx_img_alloc(&encoder->colorImage, VPX_IMG_FMT_I420, config.g_w, config.g_h, align) ||
      !vpx_img_alloc(&encoder->alphaImage, VPX_IMG_FMT_I420, config.g_w, config.g_h, align)) {
    delete encoder;
    return 0;
  }
  vpx_image_t *alpha = &encoder->alphaImage;
  const size_t chromaSize = (size_t) alpha->stride[VPX_PLANE_U] * ((config.g_h + 1) / 2);
  memset(alpha->planes[VPX_PLANE_U], 0x80, chromaSize);
  memset(alpha->planes[VPX_PLANE_V], 0x80, chromaSize);
  return jni::ptr_to_jlong(encoder);
}

static const vpx_codec_cx_pkt_t *takeFrame (vpx_codec_ctx_t *codec) {
  vpx_codec_iter_t iterator = nullptr;
  const vpx_codec_cx_pkt_t *frame = nullptr;
  const vpx_codec_cx_pkt_t *packet;
  while ((packet = vpx_codec_get_cx_data(codec, &iterator)) != nullptr) {
    if (packet->kind == VPX_CODEC_CX_FRAME_PKT) {
      if (frame != nullptr) {
        return nullptr;
      }
      frame = packet;
    }
  }
  return frame;
}

static jbyteArray toByteArray (JNIEnv *env, const vpx_codec_cx_pkt_t *packet) {
  const auto size = (jsize) packet->data.frame.sz;
  jbyteArray array = env->NewByteArray(size);
  if (array != nullptr) {
    env->SetByteArrayRegion(array, 0, size, (const jbyte *) packet->data.frame.buf);
  }
  return array;
}

JNI_FUNC(jint, encodeVp9Frame, jlong ptr, jobject bitmap, jlong timestampMs, jlong durationMs,
         jobjectArray frame) {
  if (ptr == 0 || timestampMs < 0 || durationMs <= 0) {
    return -1;
  }
  auto *encoder = jni::jlong_to_ptr<Vp9Encoder *>(ptr);
  vpx_image_t *color = &encoder->colorImage;
  vpx_image_t *alpha = &encoder->alphaImage;
  AndroidBitmapInfo info;
  if (AndroidBitmap_getInfo(env, bitmap, &info) != ANDROID_BITMAP_RESULT_SUCCESS ||
      info.format != ANDROID_BITMAP_FORMAT_RGBA_8888 ||
      info.width != color->d_w || info.height != color->d_h) {
    return -1;
  }
  void *pixels;
  if (AndroidBitmap_lockPixels(env, bitmap, &pixels) != ANDROID_BITMAP_RESULT_SUCCESS) {
    return -1;
  }
  const int width = (int) info.width;
  const int height = (int) info.height;
  const int stride = width * 4;
  encoder->straight.resize((size_t) stride * height);
  uint8_t *straight = encoder->straight.data();
  // Bitmaps are premultiplied, and their RGBA is libyuv's ABGR
  libyuv::ARGBUnattenuate((const uint8_t *) pixels, (int) info.stride, straight, stride, width,
                          height);
  AndroidBitmap_unlockPixels(env, bitmap);
  libyuv::ABGRToI420(straight, stride,
                     color->planes[VPX_PLANE_Y], color->stride[VPX_PLANE_Y],
                     color->planes[VPX_PLANE_U], color->stride[VPX_PLANE_U],
                     color->planes[VPX_PLANE_V], color->stride[VPX_PLANE_V], width, height);
  libyuv::ARGBExtractAlpha(straight, stride, alpha->planes[VPX_PLANE_Y], alpha->stride[VPX_PLANE_Y],
                           width, height);
  const auto pts = (vpx_codec_pts_t) timestampMs;
  const auto duration = (unsigned long) durationMs;
  if (vpx_codec_encode(&encoder->color, color, pts, duration, 0, VPX_DL_REALTIME) != VPX_CODEC_OK ||
      vpx_codec_encode(&encoder->alpha, alpha, pts, duration, 0, VPX_DL_REALTIME) != VPX_CODEC_OK) {
    return -1;
  }
  const vpx_codec_cx_pkt_t *colorFrame = takeFrame(&encoder->color);
  const vpx_codec_cx_pkt_t *alphaFrame = takeFrame(&encoder->alpha);
  if (colorFrame == nullptr || alphaFrame == nullptr) {
    return -1;
  }
  jbyteArray colorArray = toByteArray(env, colorFrame);
  jbyteArray alphaArray = toByteArray(env, alphaFrame);
  if (colorArray == nullptr || alphaArray == nullptr) {
    return -1;
  }
  env->SetObjectArrayElement(frame, 0, colorArray);
  env->SetObjectArrayElement(frame, 1, alphaArray);
  env->DeleteLocalRef(colorArray);
  env->DeleteLocalRef(alphaArray);
  return (colorFrame->data.frame.flags & VPX_FRAME_IS_KEY) != 0 ? 2 : 1;
}

JNI_FUNC(void, destroyVp9Encoder, jlong ptr) {
  if (ptr != 0) {
    delete jni::jlong_to_ptr<Vp9Encoder *>(ptr);
  }
}
