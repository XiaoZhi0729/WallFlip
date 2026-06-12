cmake_minimum_required(VERSION 3.18)
project(rife_ncnn)

set(CMAKE_CXX_STANDARD 17)

# NCNN (static, with Vulkan via SimpleVK - no system Vulkan needed)
set(ncnn_DIR ${CMAKE_SOURCE_DIR}/../../../ncnn-android-vulkan/${ANDROID_ABI}/lib/cmake/ncnn)
find_package(ncnn REQUIRED)

find_library(JNIGRAPHICS_LIB jnigraphics)
find_library(LOG_LIB log)
find_library(ANDROID_LIB android)

add_library(rife_ncnn SHARED
    rife_jni.cpp
    rife.cpp
    warp.cpp
)

target_include_directories(rife_ncnn PRIVATE
    ${CMAKE_SOURCE_DIR}/../../../ncnn-android-vulkan/${ANDROID_ABI}/include/ncnn
)

target_link_libraries(rife_ncnn
    ncnn
    ${JNIGRAPHICS_LIB}
    ${LOG_LIB}
    ${ANDROID_LIB}
)
