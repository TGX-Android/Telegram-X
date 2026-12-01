# opus

if(EXISTS "${OPUS_DIR}/CMakeLists.txt")
  set(OPUS_DRED ${ENABLE_TGVOIP})
  if(OPUS_DRED AND ANDROID_ABI STREQUAL "armeabi-v7a")
    # Else DNN_COMPUTE_LINEAR_IMPL of opus is undefined; NDK r24+ requires NEON
    set(OPUS_PRESUME_NEON ON)
  endif()
  add_subdirectory(
    "${OPUS_DIR}"
    "${CMAKE_BINARY_DIR}/third_party/opus"
    EXCLUDE_FROM_ALL
  )
  if(OPUS_DRED)
    target_compile_definitions(opus PRIVATE USE_WEIGHTS_FILE)
  endif()
else()
  message(WARNING "./gradlew patchOpus was not run yet")
endif()
