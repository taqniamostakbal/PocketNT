// Textures that two devices of a program share: by a handle or the older kind of number, with a keyed mutex and without,
// drawn by one and read by the other, with WARP and with the GPU's driver.
#include <windows.h>
#include <d3d11_4.h>
#include <dxgi1_2.h>
#include <stdio.h>
#include <string.h>

#include <initializer_list>

struct Dev { ID3D11Device* d; ID3D11Device1* d1; ID3D11DeviceContext* c; };
static bool same(const char* what, HRESULT hr) {
    if (SUCCEEDED(hr)) return true;
    printf("  %s: %08lx\n", what, hr);
    return false;
}
#define CK(x) if (!same(#x, x)) return
static UINT first_pixel(Dev& v, ID3D11Texture2D* t, int bytes) {
    D3D11_TEXTURE2D_DESC d;
    t->GetDesc(&d);
    d.Usage = D3D11_USAGE_STAGING, d.BindFlags = 0, d.CPUAccessFlags = D3D11_CPU_ACCESS_READ, d.MiscFlags = 0;
    ID3D11Texture2D* s = nullptr;
    if (!same("staging", v.d->CreateTexture2D(&d, nullptr, &s))) return 0;
    v.c->CopyResource(s, t);
    D3D11_MAPPED_SUBRESOURCE m;
    UINT p = 0;
    if (same("map", v.c->Map(s, 0, D3D11_MAP_READ, 0, &m))) memcpy(&p, m.pData, bytes < 4 ? bytes : 4), v.c->Unmap(s, 0);
    s->Release();
    return p;
}
static bool fill(Dev& v, ID3D11Texture2D* t, float r, float g, float b, float a) {
    ID3D11RenderTargetView* view = nullptr;
    if (!same("view", v.d->CreateRenderTargetView(t, nullptr, &view))) return false;
    float color[4] = {r, g, b, a};
    v.c->ClearRenderTargetView(view, color);
    view->Release();
    return true;
}
static void share(const char* name, Dev* v, DXGI_FORMAT format, int bytes, UINT misc) {
    printf(" %s\n", name);
    D3D11_TEXTURE2D_DESC d = {70, 50, 1, 1, format, {1, 0}, D3D11_USAGE_DEFAULT, D3D11_BIND_RENDER_TARGET | D3D11_BIND_SHADER_RESOURCE, 0, misc};
    ID3D11Texture2D *a = nullptr, *b = nullptr;
    CK(v[0].d->CreateTexture2D(&d, nullptr, &a));
    IDXGIResource1* r = nullptr;
    CK(a->QueryInterface(&r));
    HANDLE h = nullptr;
    bool nt = misc & D3D11_RESOURCE_MISC_SHARED_NTHANDLE;
    if (nt) {
        CK(r->CreateSharedHandle(nullptr, DXGI_SHARED_RESOURCE_READ | DXGI_SHARED_RESOURCE_WRITE, nullptr, &h));
        CK(v[1].d1->OpenSharedResource1(h, __uuidof(ID3D11Texture2D), (void**)&b));
        CloseHandle(h);
    } else {
        CK(r->GetSharedHandle(&h));
        CK(v[1].d->OpenSharedResource(h, __uuidof(ID3D11Texture2D), (void**)&b));
    }
    r->Release();
    D3D11_TEXTURE2D_DESC e;
    b->GetDesc(&e);
    printf("  opened: %ux%u format %d misc %x\n", e.Width, e.Height, e.Format, e.MiscFlags);
    IDXGIKeyedMutex *ma = nullptr, *mb = nullptr;
    if (misc & D3D11_RESOURCE_MISC_SHARED_KEYEDMUTEX) {
        CK(a->QueryInterface(&ma));
        CK(b->QueryInterface(&mb));
        CK(ma->AcquireSync(0, INFINITE));
        printf("  taken by the other: %lx\n", mb->AcquireSync(1, 20));
    }
    if (!fill(v[0], a, 1, 0, 0, 1)) return;
    if (ma) {
        CK(ma->ReleaseSync(1));
        printf("  with another key: %lx\n", ma->AcquireSync(0, 20));
        CK(mb->AcquireSync(1, 1000));
    } else {
        v[0].c->Flush();
        if (nt) first_pixel(v[0], a, bytes);
    }
    if (!ma) first_pixel(v[0], a, bytes);  // waits for the first device
    printf("  the second sees %08x\n", first_pixel(v[1], b, bytes));
    if (!fill(v[1], b, 0, 1, 0, 1)) return;
    if (ma) {
        CK(mb->ReleaseSync(5));
        CK(ma->AcquireSync(5, 1000));
    } else {
        first_pixel(v[1], b, bytes);
    }
    printf("  the first sees %08x\n", first_pixel(v[0], a, bytes));
    if (ma) ma->ReleaseSync(0), ma->Release();
    // What the first gives up stays for the second.
    a->Release();
    v[0].c->ClearState();
    v[0].c->Flush();
    if (mb) CK(mb->AcquireSync(0, 1000));
    printf("  still there: %08x\n", first_pixel(v[1], b, bytes));
    if (mb) mb->ReleaseSync(0), mb->Release();
    b->Release();
}
// A handle keeps a texture that no device has any more, and is the way back to it.
static void handle_only(Dev* v) {
    printf(" only a handle\n");
    D3D11_TEXTURE2D_DESC d = {70, 50, 1, 1, DXGI_FORMAT_R8G8B8A8_UNORM, {1, 0}, D3D11_USAGE_DEFAULT, D3D11_BIND_RENDER_TARGET, 0,
                              D3D11_RESOURCE_MISC_SHARED_NTHANDLE | D3D11_RESOURCE_MISC_SHARED_KEYEDMUTEX};
    HANDLE h[3];
    for (int i = 0; i < 3; ++i) {
        ID3D11Texture2D* t = nullptr;
        IDXGIResource1* r = nullptr;
        IDXGIKeyedMutex* m = nullptr;
        CK(v[0].d->CreateTexture2D(&d, nullptr, &t));
        CK(t->QueryInterface(&r));
        CK(t->QueryInterface(&m));
        CK(r->CreateSharedHandle(nullptr, DXGI_SHARED_RESOURCE_READ | DXGI_SHARED_RESOURCE_WRITE, nullptr, &h[i]));
        CK(m->AcquireSync(0, 1000));
        if (!fill(v[0], t, i == 0, i == 1, i == 2, 1)) return;
        CK(m->ReleaseSync(0));
        m->Release(), r->Release(), t->Release();
        v[0].c->ClearState();
        v[0].c->Flush();
    }
    for (int round = 0; round < 2; ++round)
        for (int i = 0; i < 3; ++i) {
            ID3D11Texture2D* t = nullptr;
            IDXGIKeyedMutex* m = nullptr;
            CK(v[1].d1->OpenSharedResource1(h[i], __uuidof(ID3D11Texture2D), (void**)&t));
            CK(t->QueryInterface(&m));
            CK(m->AcquireSync(0, 1000));
            printf("  %08x\n", first_pixel(v[1], t, 4));
            CK(m->ReleaseSync(0));
            m->Release(), t->Release();
            v[1].c->ClearState();
            v[1].c->Flush();
            if (round) CloseHandle(h[i]);
        }
}
// How new programs take turns: a fence that one device signals, once it has drawn, and the other waits for.
static void fenced(Dev* v) {
    printf(" fence\n");
    D3D11_TEXTURE2D_DESC d = {64, 64, 1, 1, DXGI_FORMAT_B8G8R8A8_UNORM, {1, 0}, D3D11_USAGE_DEFAULT,
                              D3D11_BIND_RENDER_TARGET | D3D11_BIND_SHADER_RESOURCE, 0, D3D11_RESOURCE_MISC_SHARED_NTHANDLE | D3D11_RESOURCE_MISC_SHARED};
    ID3D11Device5* d5[2];
    ID3D11DeviceContext4* c4[2];
    for (int i = 0; i < 2; ++i) {
        CK(v[i].d->QueryInterface(&d5[i]));
        CK(v[i].c->QueryInterface(&c4[i]));
    }
    ID3D11Fence *mine = nullptr, *its = nullptr;
    HANDLE shared = nullptr, picture = nullptr, done = CreateEventW(nullptr, FALSE, FALSE, nullptr);
    CK(d5[0]->CreateFence(0, D3D11_FENCE_FLAG_SHARED, __uuidof(ID3D11Fence), (void**)&mine));
    CK(mine->CreateSharedHandle(nullptr, GENERIC_ALL, nullptr, &shared));
    CK(d5[1]->OpenSharedFence(shared, __uuidof(ID3D11Fence), (void**)&its));
    ID3D11Texture2D *a = nullptr, *b = nullptr;
    IDXGIResource1* r = nullptr;
    CK(v[0].d->CreateTexture2D(&d, nullptr, &a));
    CK(a->QueryInterface(&r));
    CK(r->CreateSharedHandle(nullptr, DXGI_SHARED_RESOURCE_READ | DXGI_SHARED_RESOURCE_WRITE, nullptr, &picture));
    CK(v[1].d1->OpenSharedResource1(picture, __uuidof(ID3D11Texture2D), (void**)&b));
    for (UINT64 turn = 1; turn <= 3; ++turn) {
        CK(its->SetEventOnCompletion(turn, done));
        if (!fill(v[0], a, turn == 1, turn == 2, turn == 3, 1)) return;
        CK(c4[0]->Signal(mine, turn));
        v[0].c->Flush();
        CK(c4[1]->Wait(its, turn));
        const unsigned seen = first_pixel(v[1], b, 4);
        const bool told = WaitForSingleObject(done, 5000) == WAIT_OBJECT_0;
        printf("  %08x, at %u, event %s\n", seen, unsigned(its->GetCompletedValue()), told ? "set" : "not set");
    }
    b->Release(), r->Release(), a->Release(), its->Release(), mine->Release();
    for (int i = 0; i < 2; ++i) c4[i]->Release(), d5[i]->Release();
    CloseHandle(shared), CloseHandle(picture), CloseHandle(done);
}
int main(int argc, char** argv) {
    setvbuf(stdout, nullptr, _IONBF, 0);
    for (auto type : {D3D_DRIVER_TYPE_WARP, D3D_DRIVER_TYPE_HARDWARE}) {
        if (argc > 1 && (argv[1][0] == 'g') == (type == D3D_DRIVER_TYPE_WARP)) continue;
        printf("%s\n", type == D3D_DRIVER_TYPE_WARP ? "WARP" : "GPU");
        Dev v[2] = {};
        bool ok = true;
        for (auto& x : v) {
            ok = ok && same("device", D3D11CreateDevice(nullptr, type, nullptr, D3D11_CREATE_DEVICE_BGRA_SUPPORT, nullptr, 0, D3D11_SDK_VERSION, &x.d, nullptr, &x.c));
            ok = ok && same("device 11.1", x.d->QueryInterface(&x.d1));
        }
        if (!ok) continue;
        const UINT kNt = D3D11_RESOURCE_MISC_SHARED_NTHANDLE, kKey = D3D11_RESOURCE_MISC_SHARED_KEYEDMUTEX, kOld = D3D11_RESOURCE_MISC_SHARED;
        share("handle and keyed mutex", v, DXGI_FORMAT_B8G8R8A8_UNORM, 4, kNt | kKey);
        share("keyed mutex", v, DXGI_FORMAT_R8G8B8A8_UNORM, 4, kKey);
        share("number", v, DXGI_FORMAT_B8G8R8A8_UNORM, 4, kOld);
        share("one byte a pixel", v, DXGI_FORMAT_R8_UNORM, 1, kOld);
        share("eight bytes a pixel", v, DXGI_FORMAT_R16G16B16A16_FLOAT, 8, kNt | kKey);
        handle_only(v);
        fenced(v);
    }
}
