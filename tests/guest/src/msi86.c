// A function that the Windows Installer calls, in a DLL for 32-bit programs (tests/guest/msi.vbs).
__declspec(dllexport) unsigned __stdcall tell_others(unsigned long package) __asm__("_TellOthers");
unsigned __stdcall tell_others(unsigned long package) {
    return package ? 0 : 1603;  // ERROR_SUCCESS, ERROR_INSTALL_FAILURE
}
int __stdcall DllMain(void *module, unsigned long why, void *more) { return 1; }
