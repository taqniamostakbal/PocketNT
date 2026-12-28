@echo off
rem What programs are told about sockets, jobs, processes, memory and window classes (src\answers.cpp), and how
rem services share processes.
C:\t\answers.exe
reg query HKLM\SYSTEM\CurrentControlSet\Services\netprofm /v ImagePath | find "svchost"
reg query HKLM\SYSTEM\CurrentControlSet\Control /v SvcHostSplitThresholdInKB | find "REG_DWORD"
net start BrokerInfrastructure 2>&1 | find "successfully"
