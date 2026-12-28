@echo off
rem Windows' own files have no signature inside them: it is in the catalogs, which the cryptographic service looks up.
powershell -NoProfile -Command "'System32\gdiplus.dll', 'explorer.exe' | %% { $s = Get-AuthenticodeSignature $env:windir\$_; '{0}: {1}, {2}' -f $_, $s.Status, $s.SignatureType }"
