#pragma once
#include <windows.h>

namespace ForgeStartupScreen {
void Begin(HWND owner);
void Sync(HWND owner);
bool PaintBackground(HWND owner, HDC dc);
void End();
void Rendered();
}
