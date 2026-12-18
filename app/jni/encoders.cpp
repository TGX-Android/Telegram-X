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
#include <log.h>
#include <libyuv.h>
#include <android/bitmap.h>
#include <cstring>
#include <string>
extern "C" {
#include <libavformat/avformat.h>
}

#include "bridge.h"

#define WEBM_TIME_BASE AVRational { 1, 1000 }

static std::string errorText (int error) {
  char text[AV_ERROR_MAX_STRING_SIZE];
  av_strerror(error, text, sizeof(text));
  return text;
}

struct WebmWriter {
  AVFormatContext *format = nullptr;
  AVStream *stream = nullptr;
  AVPacket *packet = nullptr;

  ~WebmWriter () {
    av_packet_free(&packet);
    if (format != nullptr) {
      avio_closep(&format->pb);
      avformat_free_context(format);
    }
  }
};

JNI_FUNC(jlong, createWebmWriter, jstring jPath, jint width, jint height) {
  if (width <= 0 || height <= 0) {
    return 0;
  }
  const std::string path = jni::from_jstring(env, jPath);
  auto *writer = new WebmWriter();
  int ret = avformat_alloc_output_context2(&writer->format, nullptr, "webm", path.c_str());
  if (ret < 0 || writer->format == nullptr) {
    loge(TAG_COMPRESS, "can't make WebM: %s", errorText(ret).c_str());
    delete writer;
    return 0;
  }
  // vp9_superframe isn't built, and the encoder makes no hidden frames for it to merge
  writer->format->flags &= ~AVFMT_FLAG_AUTO_BSF;
  writer->packet = av_packet_alloc();
  writer->stream = avformat_new_stream(writer->format, nullptr);
  if (writer->packet == nullptr || writer->stream == nullptr) {
    delete writer;
    return 0;
  }
  writer->stream->time_base = WEBM_TIME_BASE;
  AVCodecParameters *parameters = writer->stream->codecpar;
  parameters->codec_type = AVMEDIA_TYPE_VIDEO;
  parameters->codec_id = AV_CODEC_ID_VP9;
  parameters->width = width;
  parameters->height = height;
  parameters->format = AV_PIX_FMT_YUVA420P;
  ret = avio_open(&writer->format->pb, path.c_str(), AVIO_FLAG_WRITE);
  if (ret >= 0) {
    ret = avformat_write_header(writer->format, nullptr);
  }
  if (ret < 0) {
    loge(TAG_COMPRESS, "can't start WebM: %s", errorText(ret).c_str());
    delete writer;
    return 0;
  }
  return jni::ptr_to_jlong(writer);
}

JNI_FUNC(jboolean, writeWebmFrame, jlong ptr, jbyteArray jFrame, jbyteArray jAlpha,
         jlong timestampMs, jlong durationMs, jboolean isKeyFrame) {
  if (ptr == 0) {
    return JNI_FALSE;
  }
  auto *writer = jni::jlong_to_ptr<WebmWriter *>(ptr);
  AVPacket *packet = writer->packet;
  const jsize frameSize = env->GetArrayLength(jFrame);
  const jsize alphaSize = env->GetArrayLength(jAlpha);
  if (av_new_packet(packet, frameSize) < 0) {
    return JNI_FALSE;
  }
  uint8_t *alpha = av_packet_new_side_data(packet, AV_PKT_DATA_MATROSKA_BLOCKADDITIONAL,
                                           (size_t) alphaSize + 8);
  if (alpha == nullptr) {
    av_packet_unref(packet);
    return JNI_FALSE;
  }
  // BlockAddID 1, big-endian, before the alpha
  memset(alpha, 0, 8);
  alpha[7] = 1;
  env->GetByteArrayRegion(jFrame, 0, frameSize, (jbyte *) packet->data);
  env->GetByteArrayRegion(jAlpha, 0, alphaSize, (jbyte *) alpha + 8);
  packet->pts = packet->dts = timestampMs;
  packet->duration = durationMs;
  packet->stream_index = writer->stream->index;
  if (isKeyFrame == JNI_TRUE) {
    packet->flags |= AV_PKT_FLAG_KEY;
  }
  const int ret = av_write_frame(writer->format, packet);
  av_packet_unref(packet);
  if (ret < 0) {
    loge(TAG_COMPRESS, "can't write a frame of WebM: %s", errorText(ret).c_str());
    return JNI_FALSE;
  }
  return JNI_TRUE;
}

JNI_FUNC(jboolean, finishWebmWriter, jlong ptr, jboolean save) {
  if (ptr == 0) {
    return JNI_FALSE;
  }
  auto *writer = jni::jlong_to_ptr<WebmWriter *>(ptr);
  const bool saved = save == JNI_TRUE && av_write_trailer(writer->format) >= 0;
  delete writer;
  return saved ? JNI_TRUE : JNI_FALSE;
}

JNI_FUNC(jboolean, copyBitmapToYuv, jobject bitmap, jobject yBuffer, jint yRowStride,
         jobject uBuffer, jobject vBuffer, jint uvRowStride, jint uvPixelStride) {
  auto *y = (uint8_t *) env->GetDirectBufferAddress(yBuffer);
  auto *u = (uint8_t *) env->GetDirectBufferAddress(uBuffer);
  auto *v = (uint8_t *) env->GetDirectBufferAddress(vBuffer);
  AndroidBitmapInfo info;
  if (y == nullptr || u == nullptr || v == nullptr ||
      AndroidBitmap_getInfo(env, bitmap, &info) != ANDROID_BITMAP_RESULT_SUCCESS ||
      info.format != ANDROID_BITMAP_FORMAT_RGBA_8888) {
    return JNI_FALSE;
  }
  const int width = (int) info.width;
  const int height = (int) info.height;
  const int uvWidth = (width + 1) / 2;
  const int uvHeight = (height + 1) / 2;
  const bool isInterleaved = uvPixelStride == 2;
  if (yRowStride < width || (uvPixelStride != 1 && !isInterleaved) ||
      uvRowStride < uvWidth * uvPixelStride ||
      env->GetDirectBufferCapacity(yBuffer) < (jlong) yRowStride * (height - 1) + width ||
      env->GetDirectBufferCapacity(uBuffer) < (jlong) uvRowStride * (uvHeight - 1) +
        (uvWidth - 1) * uvPixelStride + 1 ||
      env->GetDirectBufferCapacity(vBuffer) < (jlong) uvRowStride * (uvHeight - 1) +
        (uvWidth - 1) * uvPixelStride + 1) {
    return JNI_FALSE;
  }
  void *pixels;
  if (AndroidBitmap_lockPixels(env, bitmap, &pixels) != ANDROID_BITMAP_RESULT_SUCCESS) {
    return JNI_FALSE;
  }
  const auto *src = (const uint8_t *) pixels;
  const int stride = (int) info.stride;
  int ret;
  if (!isInterleaved) {
    ret = libyuv::ABGRToI420(src, stride, y, yRowStride, u, uvRowStride, v, uvRowStride, width,
                             height);
  } else if (v == u + 1) {
    ret = libyuv::ABGRToNV12(src, stride, y, yRowStride, u, uvRowStride, width, height);
  } else if (u == v + 1) {
    ret = libyuv::ABGRToNV21(src, stride, y, yRowStride, v, uvRowStride, width, height);
  } else {
    ret = -1;
  }
  AndroidBitmap_unlockPixels(env, bitmap);
  return ret == 0 ? JNI_TRUE : JNI_FALSE;
}
