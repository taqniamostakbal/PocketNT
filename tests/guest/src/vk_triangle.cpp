// End-to-end Vulkan triangle guest test (beside vk_smoke.cpp).
// Calls pntvk.dll -> D3DKMTEscape -> kernel -> pntvk daemon -> real Android Vulkan GPU
// and checks that the center pixel is red while the corner pixel is black.
#include <windows.h>

#ifndef VKAPI_CALL
#define VKAPI_CALL WINAPI
#endif

#include <cstdint>
#include <cstdio>
#include <vector>

using VkResult = int32_t;
using VkInstance = void*;
using VkPhysicalDevice = void*;
using PFN_vkVoidFunction = void (*)();
using PFN_Negotiate = VkResult(VKAPI_CALL*)(uint32_t*);
using PFN_GetInstanceProcAddr = PFN_vkVoidFunction(VKAPI_CALL*)(VkInstance, const char*);
using PFN_CreateInstance = VkResult(VKAPI_CALL*)(const void*, const void*, VkInstance*);
using PFN_DestroyInstance = void(VKAPI_CALL*)(VkInstance, const void*);
using PFN_EnumDevices = VkResult(VKAPI_CALL*)(VkInstance, uint32_t*, VkPhysicalDevice*);

struct TriangleResult {
    uint8_t center_rgba[4];
    uint8_t corner_rgba[4];
    uint32_t ok;
    int32_t vk_result;
};
using PFN_RunTriangle = VkResult(VKAPI_CALL*)(VkPhysicalDevice, TriangleResult*);

int main() {
#ifdef __x86_64__
    HMODULE icd = LoadLibraryW(L"pntvk64.dll");
#else
    HMODULE icd = LoadLibraryW(L"pntvk.dll");
#endif
    if (!icd) {
        std::printf("pntvk.dll not found (error %lu)\n", GetLastError());
        return 1;
    }

    auto negotiate = reinterpret_cast<PFN_Negotiate>(reinterpret_cast<void*>(GetProcAddress(icd, "vk_icdNegotiateLoaderICDInterfaceVersion")));
    auto gipa = reinterpret_cast<PFN_GetInstanceProcAddr>(reinterpret_cast<void*>(GetProcAddress(icd, "vk_icdGetInstanceProcAddr")));
    if (!negotiate || !gipa) {
        std::puts("missing ICD entry points");
        return 2;
    }

    uint32_t icd_ver = 5;
    if (negotiate(&icd_ver) != 0) {
        std::puts("icd negotiate failed");
        return 3;
    }

    auto create_inst = reinterpret_cast<PFN_CreateInstance>(reinterpret_cast<void*>(gipa(nullptr, "vkCreateInstance")));
    auto destroy_inst = reinterpret_cast<PFN_DestroyInstance>(reinterpret_cast<void*>(gipa(nullptr, "vkDestroyInstance")));
    auto enum_devs = reinterpret_cast<PFN_EnumDevices>(reinterpret_cast<void*>(gipa(nullptr, "vkEnumeratePhysicalDevices")));
    auto run_tri = reinterpret_cast<PFN_RunTriangle>(reinterpret_cast<void*>(gipa(nullptr, "vk_pntRunTriangleTest")));
    if (!create_inst || !destroy_inst || !enum_devs || !run_tri) {
        std::puts("missing Vulkan triangle proc addresses");
        return 4;
    }

    VkInstance inst = nullptr;
    if (create_inst(nullptr, nullptr, &inst) != 0 || !inst) {
        std::puts("gpu: none");
        return 0;
    }

    uint32_t dev_count = 0;
    if (enum_devs(inst, &dev_count, nullptr) != 0 || dev_count == 0) {
        std::puts("gpu: none");
        destroy_inst(inst, nullptr);
        return 0;
    }
    std::vector<VkPhysicalDevice> devs(dev_count);
    enum_devs(inst, &dev_count, devs.data());

    TriangleResult tr{};
    const VkResult r = run_tri(devs[0], &tr);
    std::printf("center %u,%u,%u\ncorner %u,%u,%u\n",
                tr.center_rgba[0], tr.center_rgba[1], tr.center_rgba[2],
                tr.corner_rgba[0], tr.corner_rgba[1], tr.corner_rgba[2]);
    destroy_inst(inst, nullptr);

    if (r == 0 && tr.ok) {
        std::puts("triangle ok");
        return 0;
    }
    std::printf("triangle fail (VkResult %d)\n", r);
    return 5;
}
