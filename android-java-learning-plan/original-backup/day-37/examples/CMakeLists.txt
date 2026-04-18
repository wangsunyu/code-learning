cmake_minimum_required(VERSION 3.22.1)
project("day37native")

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(day37native SHARED NativeBridge.cpp)

find_library(log-lib log)

target_link_libraries(day37native ${log-lib})
