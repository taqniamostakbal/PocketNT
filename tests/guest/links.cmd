@echo off
C:\t\links.exe
mkdir C:\t\one
echo hello>C:\t\one\x.txt
mklink /J C:\t\two C:\t\one
type C:\t\two\x.txt
rmdir /s /q C:\t\two
type C:\t\one\x.txt
rmdir /s /q C:\t\one
