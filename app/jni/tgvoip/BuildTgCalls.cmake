# tgcalls

set(TGCALLS_DIR "${TGCALLS_DEPS_DIR}/tgcalls")

# Commit Telegram X currently relies on:
# https://github.com/TelegramMessenger/tgcalls/tree/2faee3b5524f54d56c91c2058c00e11c656a74b3

# Source files list:
# https://github.com/TelegramMessenger/Telegram-iOS/blob/6e370e06d147b091b07903071cb1b8a22152492d/submodules/TgVoipWebrtc/BUILD

add_library(tgcalls STATIC
  "${TGCALLS_DIR}/tgcalls/utils/gzip.cpp"

  "${TGCALLS_DIR}/tgcalls/desktop_capturer/DesktopCaptureSourceManager.cpp"
  "${TGCALLS_DIR}/tgcalls/desktop_capturer/DesktopCaptureSourceHelper.cpp"
  "${TGCALLS_DIR}/tgcalls/desktop_capturer/DesktopCaptureSource.cpp"

  "${TGCALLS_DIR}/tgcalls/platform/android/AndroidContext.cpp"
  "${TGCALLS_DIR}/tgcalls/platform/android/AndroidInterface.cpp"
  "${TGCALLS_DIR}/tgcalls/platform/android/VideoCameraCapturer.cpp"
  "${TGCALLS_DIR}/tgcalls/platform/android/VideoCapturerInterfaceImpl.cpp"

  "${TGCALLS_DIR}/tgcalls/AudioDeviceHelper.cpp"
  "${TGCALLS_DIR}/tgcalls/ChannelManager.cpp"
  "${TGCALLS_DIR}/tgcalls/CodecSelectHelper.cpp"
  "${TGCALLS_DIR}/tgcalls/CryptoHelper.cpp"
  "${TGCALLS_DIR}/tgcalls/EncryptedConnection.cpp"
  "${TGCALLS_DIR}/tgcalls/FakeAudioDeviceModule.cpp"
  "${TGCALLS_DIR}/tgcalls/FakeVideoTrackSource.cpp"
  "${TGCALLS_DIR}/tgcalls/FieldTrialsConfig.cpp"
  "${TGCALLS_DIR}/tgcalls/Instance.cpp"
  "${TGCALLS_DIR}/tgcalls/LogSinkImpl.cpp"
  "${TGCALLS_DIR}/tgcalls/Message.cpp"
  "${TGCALLS_DIR}/tgcalls/SctpDataChannelProviderInterfaceImpl.cpp"
  "${TGCALLS_DIR}/tgcalls/StaticThreads.cpp"
  "${TGCALLS_DIR}/tgcalls/ThreadLocalObject.cpp"
  "${TGCALLS_DIR}/tgcalls/TurnCustomizerImpl.cpp"
  "${TGCALLS_DIR}/tgcalls/VideoCaptureInterface.cpp"
  "${TGCALLS_DIR}/tgcalls/VideoCaptureInterfaceImpl.cpp"

  "${TGCALLS_DIR}/tgcalls/group/GroupAudioCapturePostProcessor.cpp"
  "${TGCALLS_DIR}/tgcalls/group/GroupAv1Decision.cpp"
  "${TGCALLS_DIR}/tgcalls/group/GroupExternalAudio.cpp"
  "${TGCALLS_DIR}/tgcalls/group/GroupFrameTransformer.cpp"
  "${TGCALLS_DIR}/tgcalls/group/GroupInstanceCustomImpl.cpp"
  "${TGCALLS_DIR}/tgcalls/group/GroupInstanceReferenceImpl.cpp"
  "${TGCALLS_DIR}/tgcalls/group/GroupJoinPayloadInternal.cpp"
  "${TGCALLS_DIR}/tgcalls/group/GroupNetworkManager.cpp"
  "${TGCALLS_DIR}/tgcalls/group/GroupOpusDred.cpp"
  "${TGCALLS_DIR}/tgcalls/group/GroupReferenceFieldTrials.cpp"
  "${TGCALLS_DIR}/tgcalls/group/GroupVideoPayloadTypes.cpp"
  "${TGCALLS_DIR}/tgcalls/group/ScreencastSendParameters.cpp"

  "${TGCALLS_DIR}/tgcalls/v2/ContentNegotiation.cpp"
  "${TGCALLS_DIR}/tgcalls/v2/ExternalSignalingConnection.cpp"
  "${TGCALLS_DIR}/tgcalls/v2/MtProtoDtlsTransport.cpp"
  "${TGCALLS_DIR}/tgcalls/v2/InstanceNetworking.cpp"
  "${TGCALLS_DIR}/tgcalls/v2/InstanceV2Impl.cpp"
  "${TGCALLS_DIR}/tgcalls/v2/InstanceV2CompatImpl.cpp"
  "${TGCALLS_DIR}/tgcalls/v2/InstanceV2ReferenceImpl.cpp"
  "${TGCALLS_DIR}/tgcalls/v2/NativeNetworkingImpl.cpp"
  "${TGCALLS_DIR}/tgcalls/v2/RawTcpSocket.cpp"
  "${TGCALLS_DIR}/tgcalls/v2/ReflectorPort.cpp"
  "${TGCALLS_DIR}/tgcalls/v2/ReflectorRelayPortFactory.cpp"
  "${TGCALLS_DIR}/tgcalls/v2/Signaling.cpp"
  "${TGCALLS_DIR}/tgcalls/v2/SignalingEncryption.cpp"
  "${TGCALLS_DIR}/tgcalls/v2/SignalingConnection.cpp"
  "${TGCALLS_DIR}/tgcalls/v2/SignalingSctpConnection.cpp"
  "${TGCALLS_DIR}/tgcalls/v2/CustomDcSctpSocket.cpp"
  "${TGCALLS_DIR}/tgcalls/v2/VideoStatsLog.cpp"
)

target_include_directories(tgcalls PRIVATE
  "${CMAKE_HOME_DIRECTORY}"
)
target_include_directories(tgcalls PUBLIC
  "${TGCALLS_DIR}"
  "${TGCALLS_DIR}/tgcalls"
)

target_compile_definitions(tgcalls PRIVATE
  TGCALLS_ENABLE_OPUS_DRED
)
# Before the headers of Chromium's third_party: opus as the app builds it
target_include_directories(tgcalls BEFORE PRIVATE
  "${STUB_DIR}"
)

target_compile_options(tgcalls PUBLIC
  -Wall -Werror -Wno-deprecated-declarations
  -fno-strict-aliasing
  -frtti
  -funroll-loops
  -fexceptions
  -fno-math-errno
)

target_link_libraries(tgcalls PRIVATE
  rnnoise
  json11
  z
  absl
  webrtc
)
