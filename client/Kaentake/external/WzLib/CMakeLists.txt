cmake_minimum_required(VERSION 3.14)
project(WzLib)

set(WZLIB_NAME "WzLib" CACHE STRING "Name of the WzLib target")
set(CMAKE_CXX_STANDARD 17)
find_package(Python3 REQUIRED COMPONENTS Interpreter)


# Generate TLB files
option(WZLIB_USE_PREBUILT_TLB "Use existing TLB files in the build directory" OFF)
set(IDL_DIR ${CMAKE_CURRENT_SOURCE_DIR})
set(IDL_FILES
    IWzArchive.idl
    IWzSeekableArchive.idl
    IWzSerialize.idl
    IWzProperty.idl
    IWzNameSpace.idl
    IWzWritableNameSpace.idl
    IWzPackage.idl
    IWzFileSystem.idl
    IWzResMan.idl
    IWzUOL.idl
    IWzCanvas.idl
    IWzSound.idl
    IWzShape2D.idl
    IWzConvex2D.idl
    IWzVector2D.idl
    IWzGr2DLayer.idl
    IWzGr2D.idl
)

set(TLB_FILES "")
foreach(IDL_FILE IN LISTS IDL_FILES)
    get_filename_component(IDL_NAME ${IDL_FILE} NAME_WE)
    set(TLB_FILE "${CMAKE_CURRENT_BINARY_DIR}/${IDL_NAME}.tlb")

    if(NOT WZLIB_USE_PREBUILT_TLB)
        add_custom_command(
            OUTPUT ${TLB_FILE}
            COMMAND midl /nologo /win32 /I ${IDL_DIR} /tlb ${TLB_FILE} ${IDL_FILE}
            DEPENDS ${IDL_FILE}
            COMMENT "Running MIDL on ${IDL_FILE}"
            VERBATIM
        )
    endif()
    list(APPEND TLB_FILES ${TLB_FILE})
endforeach()

set(IDL_TARGET_NAME ${WZLIB_NAME}_IDL)
add_custom_target(${IDL_TARGET_NAME} DEPENDS ${TLB_FILES})


# Generate TLH files
set(GENERATOR_NAME ${WZLIB_NAME}_TLH)
add_library(${GENERATOR_NAME} STATIC
    generate.cpp
)

add_dependencies(${GENERATOR_NAME} ${IDL_TARGET_NAME})

target_include_directories(${GENERATOR_NAME} PRIVATE
    ${CMAKE_CURRENT_BINARY_DIR}
)

if(CMAKE_GENERATOR MATCHES "^Visual Studio")
    set(TLH_OUTPUT_DIR "${CMAKE_CURRENT_BINARY_DIR}/${GENERATOR_NAME}.dir/${CMAKE_CFG_INTDIR}")
else()
    set(TLH_OUTPUT_DIR "${CMAKE_CURRENT_BINARY_DIR}/CMakeFiles/${GENERATOR_NAME}.dir")
endif()


# Process into header files
add_custom_command(
    TARGET ${GENERATOR_NAME} POST_BUILD
    COMMAND ${Python3_EXECUTABLE} ${CMAKE_CURRENT_SOURCE_DIR}/process.py ${TLH_OUTPUT_DIR} ${CMAKE_CURRENT_SOURCE_DIR}/include/WzLib
)


# Add library
set(LIBRARY_NAME ${WZLIB_NAME})
add_library(${LIBRARY_NAME} INTERFACE)

add_dependencies(${LIBRARY_NAME} ${GENERATOR_NAME})

target_include_directories(${LIBRARY_NAME} INTERFACE
    $<BUILD_INTERFACE:${CMAKE_CURRENT_SOURCE_DIR}/include>
    $<INSTALL_INTERFACE:include>
)

target_compile_features(${LIBRARY_NAME} INTERFACE cxx_std_17)
