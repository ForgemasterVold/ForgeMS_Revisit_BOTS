#pragma once

#include <cstddef>
#include <cstdint>

// Applies ForgeMS-specific, guarded client patches after Kaentake has confirmed
// that the v83 client image is unpacked. A failed patch never blocks startup.
void AttachForgeMsPatches();

// Writes a nonfatal ForgeMS client message to ForgeMSKaentake.log.
void LogForgeMsClientMessage(const char* message);

// Verifies bytes in the unpacked, supported v83 client image. targetRva is
// relative to MapleStory's 0x00400000 image base.
bool VerifyForgeMsClientRegion(const char* name, std::uintptr_t targetRva,
        const unsigned char* expected, std::size_t size);

// Replaces one complete, verified region. The write is skipped safely when the
// build or original bytes do not match. Reapplying an already-patched region is
// treated as success.
bool ApplyForgeMsClientRegionPatch(const char* name, std::uintptr_t targetRva,
        const unsigned char* expected, const unsigned char* replacement, std::size_t size);
