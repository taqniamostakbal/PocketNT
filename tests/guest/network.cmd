@echo off
rem Needs the internet: names, ICMP, TCP and TLS through Windows' own services.
nslookup example.com >nul 2>nul
echo nslookup %errorlevel%
ping.exe -n 1 example.com >nul
echo ping %errorlevel%
ping.exe -4 -n 1 -w 1000 192.0.2.77 >nul
echo ping nobody %errorlevel%
curl.exe -s -o nul -w "http %%{http_code}" http://example.com/
echo.
curl.exe -s -o nul -w "https %%{http_code}" https://example.com/
echo.
curl.exe -s -o nul https://expired.badssl.com/
echo expired certificate %errorlevel%
netstat.exe -an | find /c "LISTENING" >nul
echo netstat %errorlevel%
rem A .NET program for any CPU has the header of a 32-bit one. Windows is to give it the 64-bit part that knows TLS.
echo class P { static void Main() { var a = (System.Net.HttpWebResponse)System.Net.WebRequest.Create("https://example.com/").GetResponse(); System.Console.WriteLine(".NET {0}", (int)a.StatusCode); } } > C:\t\net.cs
C:\Windows\Microsoft.NET\FrameworkArm64\v4.0.30319\csc.exe /nologo /out:C:\t\net.exe C:\t\net.cs
C:\t\net.exe 2>nul
del C:\t\net.cs C:\t\net.exe
