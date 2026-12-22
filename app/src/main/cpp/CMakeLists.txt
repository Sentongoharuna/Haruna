cmake_minimum_required(VERSION 3.22.1)
project(du_photo LANGUAGES CXX)
add_library(du_photo SHARED stack_jni.cpp)
target_compile_features(du_photo PRIVATE cxx_std_17)
target_compile_options(du_photo PRIVATE -O3 -Wall -Wextra -fvisibility=hidden)
target_link_options(du_photo PRIVATE "-Wl,-z,max-page-size=16384")

target_sources(du_photo PRIVATE interview50.cpp)
target_link_libraries(du_photo PRIVATE jnigraphics)

target_sources(du_photo PRIVATE video78.cpp)
