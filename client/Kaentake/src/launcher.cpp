#include "debug.h"
#include "constants.h"
#include <windows.h>
#include <detours.h>


namespace {
class ScopedHandle {
    HANDLE handle_;
public:
    explicit ScopedHandle(HANDLE handle) : handle_(handle) {}
    ~ScopedHandle() { if (handle_ && handle_ != INVALID_HANDLE_VALUE) CloseHandle(handle_); }
    ScopedHandle(const ScopedHandle&) = delete;
    ScopedHandle& operator=(const ScopedHandle&) = delete;
};
}

int WINAPI WinMain(HINSTANCE hInstance, HINSTANCE hPrevInstance, LPSTR lpCmdLine, int nShowCmd) {
    STARTUPINFOA si;
    PROCESS_INFORMATION pi;
    ZeroMemory(&si, sizeof(si));
    ZeroMemory(&pi, sizeof(pi));
    si.cb = sizeof(STARTUPINFOA);

    if (!DetourCreateProcessWithDllExA("MapleStory.exe", lpCmdLine, NULL, NULL, FALSE, CREATE_SUSPENDED, NULL, NULL, &si, &pi, "kaentake.dll", NULL)) {
        DWORD dwError = GetLastError();
        LPSTR sErrorMessage = nullptr;
        FormatMessageA(FORMAT_MESSAGE_ALLOCATE_BUFFER | FORMAT_MESSAGE_FROM_SYSTEM | FORMAT_MESSAGE_IGNORE_INSERTS, nullptr, dwError, 0, (LPSTR)&sErrorMessage, 0, nullptr);
        ErrorMessage("Could not start MapleStory.exe [%d]\n%s", dwError, sErrorMessage);
        LocalFree(sErrorMessage);
        return 1;
    }
    ScopedHandle processHandle(pi.hProcess);
    ScopedHandle threadHandle(pi.hThread);
    if (ResumeThread(pi.hThread) == static_cast<DWORD>(-1)) {
        ErrorMessage("ResumeThread failed [%d]", GetLastError());
        TerminateProcess(pi.hProcess, 1); // Only our newly created suspended child.
        return 1;
    }
    if (WaitForSingleObject(pi.hProcess, INFINITE) != WAIT_OBJECT_0) {
        ErrorMessage("WaitForSingleObject failed [%d]", GetLastError());
        return 1;
    }

    DWORD dwExitCode;
    if (!GetExitCodeProcess(pi.hProcess, &dwExitCode)) {
        ErrorMessage("GetExitCodeProcess failed [%d]", GetLastError());
        return 1;
    }
    return 0;
}