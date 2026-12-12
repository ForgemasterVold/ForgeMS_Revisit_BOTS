#include "pch.h"
#include "StartupScreen.h"
#include <mfapi.h>
#include <mfplay.h>

#pragma comment(lib, "mfuuid.lib")
#pragma comment(lib, "ole32.lib")

// This covers CWvsApp::SetUp, not CLogo (Kaentake bypasses CLogo).
// All window/GDI ownership stays on the game's main thread.
namespace {
HWND g_owner = nullptr;
HWND g_cover = nullptr;
HBITMAP g_bitmap = nullptr;
BITMAP g_size{};
bool g_active = false;
bool g_painted = false;
IMFPMediaPlayer* g_video = nullptr;
bool g_mediaStarted = false;
bool g_comStarted = false;
HMODULE g_mediaModule = nullptr;
HMODULE g_playModule = nullptr;
decltype(&MFShutdown) g_mediaShutdown = nullptr;
volatile LONG g_videoGeneration = 0;
volatile LONG g_playingGeneration = -1;
volatile LONG g_liveVideoCallbacks = 0;
constexpr wchar_t kClass[] = L"ForgeMSStartupArtwork";

void Trace(const char* event) {
    wchar_t path[MAX_PATH]{};
    DWORD length = GetModuleFileNameW(nullptr, path, MAX_PATH);
    if (!length || length >= MAX_PATH) return;
    wchar_t* name = wcsrchr(path, L'\\');
    if (!name || FAILED(StringCchCopyW(name + 1, MAX_PATH - (name + 1 - path), L"ForgeMSStartup.log"))) return;
    HANDLE file = CreateFileW(path, FILE_APPEND_DATA, FILE_SHARE_READ | FILE_SHARE_WRITE,
        nullptr, OPEN_ALWAYS, FILE_ATTRIBUTE_NORMAL, nullptr);
    if (file == INVALID_HANDLE_VALUE) return;
    char line[256]{};
    int count = _snprintf_s(line, sizeof(line), _TRUNCATE, "pid=%lu tick=%llu %s\r\n",
        GetCurrentProcessId(), GetTickCount64(), event);
    DWORD written = 0;
    if (count > 0) WriteFile(file, line, static_cast<DWORD>(count), &written, nullptr);
    CloseHandle(file);
}

bool VideoPlaying() {
    return g_video && InterlockedCompareExchange(&g_playingGeneration, 0, 0) ==
        InterlockedCompareExchange(&g_videoGeneration, 0, 0);
}

class VideoCallback final : public IMFPMediaPlayerCallback {
    volatile LONG refs_ = 1;
    LONG generation_;
    volatile LONG looping_ = 0;
public:
    explicit VideoCallback(LONG generation) : generation_(generation) { InterlockedIncrement(&g_liveVideoCallbacks); }
    ~VideoCallback() { InterlockedDecrement(&g_liveVideoCallbacks); }
    STDMETHODIMP QueryInterface(REFIID iid, void** result) override {
        if (!result) return E_POINTER;
        *result = nullptr;
        if (iid != __uuidof(IUnknown) && iid != __uuidof(IMFPMediaPlayerCallback)) return E_NOINTERFACE;
        *result = static_cast<IMFPMediaPlayerCallback*>(this); AddRef(); return S_OK;
    }
    STDMETHODIMP_(ULONG) AddRef() override { return InterlockedIncrement(&refs_); }
    STDMETHODIMP_(ULONG) Release() override {
        ULONG count = InterlockedDecrement(&refs_);
        if (!count) delete this;
        return count;
    }
    void STDMETHODCALLTYPE OnMediaPlayerEvent(MFP_EVENT_HEADER* event) override {
        if (!event || generation_ != InterlockedCompareExchange(&g_videoGeneration, 0, 0)) return;
        if (FAILED(event->hrEvent)) {
            InterlockedExchange(&g_playingGeneration, -1);
            Trace("Video playback unavailable; retaining artwork fallback");
            return;
        }
        // Use the event's retained player reference, never a shared raw pointer.
        if (event->eEventType == MFP_EVENT_TYPE_PLAY) {
            InterlockedExchange(&g_playingGeneration, generation_);
            Trace("ForgeMSLoading.mp4 playback started");
        } else if (event->eEventType == MFP_EVENT_TYPE_PLAYBACK_ENDED) {
            PROPVARIANT position{}; position.vt = VT_I8; position.hVal.QuadPart = 0;
            InterlockedExchange(&looping_, 1);
            if (FAILED(event->pMediaPlayer->SetPosition(MFP_POSITIONTYPE_100NS, &position))) InterlockedExchange(&looping_, 0);
        } else if (event->eEventType == MFP_EVENT_TYPE_POSITION_SET && InterlockedExchange(&looping_, 0)) {
            event->pMediaPlayer->Play();
        }
    }
};

void StartVideo() {
    wchar_t path[MAX_PATH]{};
    DWORD length = GetModuleFileNameW(nullptr, path, MAX_PATH);
    if (!length || length >= MAX_PATH) return;
    wchar_t* name = wcsrchr(path, L'\\');
    if (!name || FAILED(StringCchCopyW(name + 1, MAX_PATH - (name + 1 - path), L"ForgeMSLoading.mp4")) ||
        GetFileAttributesW(path) == INVALID_FILE_ATTRIBUTES) return;
    HRESULT com = CoInitializeEx(nullptr, COINIT_APARTMENTTHREADED);
    g_comStarted = SUCCEEDED(com);
    if (FAILED(com) && com != RPC_E_CHANGED_MODE) { Trace("COM video initialization failed; using artwork"); return; }
    // Optional system components are loaded here, never from DLL loader startup.
    // Windows installations without Media Foundation can still use the artwork.
    g_mediaModule = LoadLibraryExW(L"mfplat.dll", nullptr, LOAD_LIBRARY_SEARCH_SYSTEM32);
    g_playModule = LoadLibraryExW(L"mfplay.dll", nullptr, LOAD_LIBRARY_SEARCH_SYSTEM32);
    auto startup = g_mediaModule ? reinterpret_cast<decltype(&MFStartup)>(GetProcAddress(g_mediaModule, "MFStartup")) : nullptr;
    g_mediaShutdown = g_mediaModule ? reinterpret_cast<decltype(&MFShutdown)>(GetProcAddress(g_mediaModule, "MFShutdown")) : nullptr;
    auto createPlayer = g_playModule ? reinterpret_cast<decltype(&MFPCreateMediaPlayer)>(GetProcAddress(g_playModule, "MFPCreateMediaPlayer")) : nullptr;
    if (!startup || !g_mediaShutdown || !createPlayer) { Trace("Windows media components unavailable; using artwork"); return; }
    HRESULT hr = startup(MF_VERSION, MFSTARTUP_FULL);
    if (FAILED(hr)) { Trace("Windows media initialization failed; using artwork"); return; }
    g_mediaStarted = true;
    auto* callback = new(std::nothrow) VideoCallback(InterlockedIncrement(&g_videoGeneration));
    if (!callback) return;
    // Setup loads WZ synchronously. Free-threaded callbacks let playback proceed
    // during that interval without pumping game/network messages recursively.
    hr = createPlayer(path, TRUE, MFP_OPTION_FREE_THREADED_CALLBACK,
        callback, g_cover, &g_video);
    callback->Release();
    if (SUCCEEDED(hr)) g_video->SetBorderColor(RGB(0, 0, 0));
    else Trace("MP4 player creation failed; using artwork");
}

void Paint(HWND window, HDC dc) {
    RECT area{};
    GetClientRect(window, &area);
    FillRect(dc, &area, static_cast<HBRUSH>(GetStockObject(BLACK_BRUSH)));
    if (!g_bitmap || g_size.bmWidth <= 0 || g_size.bmHeight <= 0) return;
    const int width = area.right - area.left;
    const int height = area.bottom - area.top;
    if (width <= 0 || height <= 0) return;
    const double scale = (std::min)(double(width) / g_size.bmWidth,
                                   double(height) / g_size.bmHeight);
    const int drawWidth = (std::max)(1, int(g_size.bmWidth * scale));
    const int drawHeight = (std::max)(1, int(g_size.bmHeight * scale));
    HDC memory = CreateCompatibleDC(dc);
    if (!memory) return;
    HGDIOBJ old = SelectObject(memory, g_bitmap);
    int mode = SetStretchBltMode(dc, HALFTONE);
    POINT origin{};
    SetBrushOrgEx(dc, 0, 0, &origin);
    StretchBlt(dc, (width - drawWidth) / 2, (height - drawHeight) / 2,
        drawWidth, drawHeight, memory, 0, 0, g_size.bmWidth, g_size.bmHeight, SRCCOPY);
    SetBrushOrgEx(dc, origin.x, origin.y, nullptr);
    SetStretchBltMode(dc, mode);
    SelectObject(memory, old);
    DeleteDC(memory);
}

LRESULT CALLBACK CoverProc(HWND window, UINT message, WPARAM wParam, LPARAM lParam) {
    if (message == WM_ERASEBKGND) { if (!VideoPlaying()) Paint(window, reinterpret_cast<HDC>(wParam)); return 1; }
    if (message == WM_PAINT) {
        PAINTSTRUCT ps{};
        HDC dc = BeginPaint(window, &ps);
        if (VideoPlaying()) g_video->UpdateVideo(); else Paint(window, dc);
        EndPaint(window, &ps);
        return 0;
    }
    if (message == WM_NCHITTEST) return HTTRANSPARENT;
    if (message == WM_MOUSEACTIVATE) return MA_NOACTIVATE;
    return DefWindowProcW(window, message, wParam, lParam);
}
}

void ForgeStartupScreen::Begin(HWND owner) {
    End();
    g_owner = owner;
    g_active = true;
    g_painted = false;
    wchar_t path[MAX_PATH]{};
    DWORD length = GetModuleFileNameW(nullptr, path, MAX_PATH);
    if (length && length < MAX_PATH) {
        wchar_t* name = wcsrchr(path, L'\\');
        if (name && SUCCEEDED(StringCchCopyW(name + 1, MAX_PATH - (name + 1 - path), L"ForgeMSLoading.bmp"))) {
            g_bitmap = static_cast<HBITMAP>(LoadImageW(nullptr, path, IMAGE_BITMAP, 0, 0,
                LR_LOADFROMFILE | LR_CREATEDIBSECTION));
            if (g_bitmap) GetObjectW(g_bitmap, sizeof(g_size), &g_size);
        }
    }
    WNDCLASSW wc{};
    wc.lpfnWndProc = CoverProc;
    wc.hInstance = GetModuleHandleW(nullptr);
    wc.lpszClassName = kClass;
    wc.hbrBackground = static_cast<HBRUSH>(GetStockObject(BLACK_BRUSH));
    if (!RegisterClassW(&wc) && GetLastError() != ERROR_CLASS_ALREADY_EXISTS) return;
    // Owned, non-activating client-area cover survives the Direct3D initial clear.
    // The original game's title bar, close button and focus remain available.
    g_cover = CreateWindowExW(WS_EX_TOOLWINDOW | WS_EX_NOACTIVATE | WS_EX_TRANSPARENT,
        kClass, L"ForgeMS loading", WS_POPUP, 0, 0, 0, 0, owner, nullptr, wc.hInstance, nullptr);
    SetClassLongPtrW(owner, GCLP_HBRBACKGROUND,
        reinterpret_cast<LONG_PTR>(GetStockObject(BLACK_BRUSH)));
    Sync(owner);
    Trace(g_bitmap ? "Artwork loaded" : "Artwork unavailable; black fallback");
    if (g_cover) StartVideo();
    OutputDebugStringW(g_bitmap ? L"[ForgeMS] Startup artwork loaded.\n" :
        L"[ForgeMS] Startup artwork unavailable; using black background.\n");
}

void ForgeStartupScreen::Sync(HWND owner) {
    if (!g_active || owner != g_owner || !g_cover) return;
    if (IsIconic(owner) || !IsWindowVisible(owner)) { ShowWindow(g_cover, SW_HIDE); return; }
    RECT area{};
    GetClientRect(owner, &area);
    POINT pt{area.left, area.top};
    ClientToScreen(owner, &pt);
    SetWindowPos(g_cover, HWND_TOP, pt.x, pt.y, area.right - area.left,
        area.bottom - area.top, SWP_NOACTIVATE | SWP_SHOWWINDOW);
    InvalidateRect(g_cover, nullptr, FALSE);
    UpdateWindow(g_cover);
    if (VideoPlaying()) g_video->UpdateVideo();
    if (!g_painted && IsWindowVisible(g_cover)) {
        g_painted = true;
        Trace("Startup artwork cover painted and visible");
    }
}

bool ForgeStartupScreen::PaintBackground(HWND owner, HDC dc) {
    if (!g_active || owner != g_owner) return false;
    Paint(owner, dc);
    return true;
}

void ForgeStartupScreen::End() {
    if (g_active) Trace("Startup cover released");
    g_active = false;
    InterlockedIncrement(&g_videoGeneration); // retire all callbacks before shutdown
    InterlockedExchange(&g_playingGeneration, -1);
    if (g_video) {
        g_video->Shutdown();
        g_video->Release();
        g_video = nullptr;
    }
    if (g_mediaStarted && g_mediaShutdown) g_mediaShutdown();
    g_mediaStarted = false;
    g_mediaShutdown = nullptr;
    if (g_playModule) FreeLibrary(g_playModule);
    g_playModule = nullptr;
    if (g_mediaModule) FreeLibrary(g_mediaModule);
    g_mediaModule = nullptr;
    if (g_comStarted) CoUninitialize();
    g_comStarted = false;
    if (g_cover && IsWindow(g_cover)) DestroyWindow(g_cover);
    g_cover = nullptr;
    g_owner = nullptr;
    if (g_bitmap) DeleteObject(g_bitmap);
    g_bitmap = nullptr;
    g_size = {};
}

void ForgeStartupScreen::Rendered() {
    if (!g_active) return;
    Trace("First login frame rendered; handing off to game");
    End();
}
