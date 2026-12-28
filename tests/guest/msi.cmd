@echo off
rem A package made here is installed and removed by the Windows Installer.
del C:\t\sample.msi 2>nul
cscript //nologo C:\t\msi.vbs
rem It is opened as by a double click: without Windows' 32-bit part our shell finds a way around the package's,
rem which the installer remembers.
pntshell msi C:\t\sample.msi /qn
echo install %errorlevel%
type "C:\Program Files\PNTTEST\payload.txt"
echo.
reg query HKLM\Software\PntTestPackage /v Installed | find "yes"
if exist "C:\ProgramData\Microsoft\Windows\Start Menu\Programs\PocketNT Test Package.lnk" echo shortcut
reg query HKLM\Software\Microsoft\Windows\CurrentVersion\Uninstall\{7E0C2B52-5B1D-4E0A-9D0B-5B0D6A1F0C11} /v DisplayName | find "Test Package"
msiexec /x C:\t\sample.msi /qn
echo remove %errorlevel%
if not exist "C:\Program Files\PNTTEST\payload.txt" echo file gone
if not exist "C:\ProgramData\Microsoft\Windows\Start Menu\Programs\PocketNT Test Package.lnk" echo shortcut gone
reg query HKLM\Software\PntTestPackage >nul 2>nul
echo key %errorlevel%
del C:\t\sample.msi C:\t\payload.txt
