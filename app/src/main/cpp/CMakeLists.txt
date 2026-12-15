cmake_minimum_required(VERSION 3.22)
project(lemme C)
# SVOX Pico from naggety/picotts 21089d223e177ba3cb7e385db8613a093dff74b5
file(GLOB sources pico/*.c)
add_library(lemme SHARED voice.c ${sources})
target_compile_options(lemme PRIVATE -fwrapv -fno-strict-aliasing)
target_link_options(lemme PRIVATE -Wl,-z,max-page-size=16384)
target_link_libraries(lemme m)
