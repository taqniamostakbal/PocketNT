' Writes a small installation package, C:\t\sample.msi: one component with a file next to the package, a shortcut
' in the Start menu and a value in the registry. When all is done it calls a DLL for 32-bit programs, as many packages do
' (src/msi86.c). With Windows' 32-bit part it is called, without it our shell leaves the call out.
Set installer = CreateObject("WindowsInstaller.Installer")
Set fso = CreateObject("Scripting.FileSystemObject")
Set f = fso.CreateTextFile("C:\t\payload.txt", True)
f.Write "from the package"
f.Close
Set db = installer.OpenDatabase("C:\t\sample.msi", 3)

Sub Run(sql)
    Set v = db.OpenView(sql)
    v.Execute
    v.Close
End Sub

Sub Rows(table, columns, values)
    For Each r In Split(values, "; ")
        Run "INSERT INTO `" & table & "` (`" & Replace(columns, ",", "`,`") & "`) VALUES (" & r & ")"
    Next
End Sub

Run "CREATE TABLE `Property` (`Property` CHAR(72) NOT NULL, `Value` LONGCHAR NOT NULL LOCALIZABLE PRIMARY KEY `Property`)"
Run "CREATE TABLE `Directory` (`Directory` CHAR(72) NOT NULL, `Directory_Parent` CHAR(72), `DefaultDir` CHAR(255) NOT NULL LOCALIZABLE PRIMARY KEY `Directory`)"
Run "CREATE TABLE `Component` (`Component` CHAR(72) NOT NULL, `ComponentId` CHAR(38), `Directory_` CHAR(72) NOT NULL, `Attributes` SHORT NOT NULL, `Condition` CHAR(255), `KeyPath` CHAR(72) PRIMARY KEY `Component`)"
Run "CREATE TABLE `Feature` (`Feature` CHAR(38) NOT NULL, `Feature_Parent` CHAR(38), `Title` CHAR(64) LOCALIZABLE, `Description` CHAR(255) LOCALIZABLE, `Display` SHORT, `Level` SHORT NOT NULL, `Directory_` CHAR(72), `Attributes` SHORT NOT NULL PRIMARY KEY `Feature`)"
Run "CREATE TABLE `FeatureComponents` (`Feature_` CHAR(38) NOT NULL, `Component_` CHAR(72) NOT NULL PRIMARY KEY `Feature_`, `Component_`)"
Run "CREATE TABLE `File` (`File` CHAR(72) NOT NULL, `Component_` CHAR(72) NOT NULL, `FileName` CHAR(255) NOT NULL LOCALIZABLE, `FileSize` LONG NOT NULL, `Version` CHAR(72), `Language` CHAR(20), `Attributes` SHORT, `Sequence` SHORT NOT NULL PRIMARY KEY `File`)"
Run "CREATE TABLE `Media` (`DiskId` SHORT NOT NULL, `LastSequence` SHORT NOT NULL, `DiskPrompt` CHAR(64) LOCALIZABLE, `Cabinet` CHAR(255), `VolumeLabel` CHAR(32), `Source` CHAR(72) PRIMARY KEY `DiskId`)"
Run "CREATE TABLE `Registry` (`Registry` CHAR(72) NOT NULL, `Root` SHORT NOT NULL, `Key` CHAR(255) NOT NULL LOCALIZABLE, `Name` CHAR(255) LOCALIZABLE, `Value` LONGCHAR LOCALIZABLE, `Component_` CHAR(72) NOT NULL PRIMARY KEY `Registry`)"
Run "CREATE TABLE `Shortcut` (`Shortcut` CHAR(72) NOT NULL, `Directory_` CHAR(72) NOT NULL, `Name` CHAR(128) NOT NULL LOCALIZABLE, `Component_` CHAR(72) NOT NULL, `Target` CHAR(72) NOT NULL, `Arguments` CHAR(255), `Description` CHAR(255) LOCALIZABLE, `Hotkey` SHORT, `Icon_` CHAR(72), `IconIndex` SHORT, `ShowCmd` SHORT, `WkDir` CHAR(72) PRIMARY KEY `Shortcut`)"
Run "CREATE TABLE `Binary` (`Name` CHAR(72) NOT NULL, `Data` OBJECT NOT NULL PRIMARY KEY `Name`)"
Run "CREATE TABLE `CustomAction` (`Action` CHAR(72) NOT NULL, `Type` SHORT NOT NULL, `Source` CHAR(72), `Target` CHAR(255) PRIMARY KEY `Action`)"
Run "CREATE TABLE `InstallExecuteSequence` (`Action` CHAR(72) NOT NULL, `Condition` CHAR(255), `Sequence` SHORT PRIMARY KEY `Action`)"

Rows "Property", "Property,Value", "'ProductCode','{7E0C2B52-5B1D-4E0A-9D0B-5B0D6A1F0C11}'; 'ProductName','PocketNT Test Package'; 'ProductVersion','1.0.0'; 'ProductLanguage','1033'; 'Manufacturer','PocketNT'; 'ALLUSERS','1'"
Rows "Directory", "Directory,Directory_Parent,DefaultDir", "'TARGETDIR','','SourceDir'; 'ProgramFiles64Folder','TARGETDIR','.'; 'INSTALLDIR','ProgramFiles64Folder','PNTTEST:.'; 'ProgramMenuFolder','TARGETDIR','.'"
Rows "Component", "Component,ComponentId,Directory_,Attributes,KeyPath", "'Main','{7E0C2B52-5B1D-4E0A-9D0B-5B0D6A1F0C12}','INSTALLDIR',256,'payload'"
Rows "Feature", "Feature,Level,Attributes", "'All',1,0"
Rows "FeatureComponents", "Feature_,Component_", "'All','Main'"
Rows "File", "File,Component_,FileName,FileSize,Attributes,Sequence", "'payload','Main','payload.txt',16,512,1"
Rows "Media", "DiskId,LastSequence", "1,1"
Rows "Registry", "Registry,Root,Key,Name,Value,Component_", "'r',2,'Software\PntTestPackage','Installed','yes','Main'"
Rows "Shortcut", "Shortcut,Directory_,Name,Component_,Target", "'s','ProgramMenuFolder','PNTTEST|PocketNT Test Package','Main','[#payload]'"
Rows "InstallExecuteSequence", "Action,Sequence", "'CostInitialize',800; 'FileCost',900; 'CostFinalize',1000; 'InstallValidate',1400; 'InstallInitialize',1500; 'ProcessComponents',1600; 'UnpublishFeatures',1800; 'RemoveRegistryValues',2600; 'RemoveShortcuts',3200; 'RemoveFiles',3500; 'InstallFiles',4000; 'CreateShortcuts',4500; 'WriteRegistryValues',5000; 'RegisterProduct',6100; 'PublishFeatures',6300; 'PublishProduct',6400; 'InstallFinalize',6600; 'TellOthers',6601"
Rows "CustomAction", "Action,Type,Source,Target", "'TellOthers',1,'TestCA_X86','TellOthers'"
Set r = installer.CreateRecord(2)
r.StringData(1) = "TestCA_X86"
r.SetStream 2, "C:\t\msi86.dll"
Set v = db.OpenView("INSERT INTO `Binary` (`Name`, `Data`) VALUES (?, ?)")
v.Execute r
v.Close

Set si = db.SummaryInformation(20)
si.Property(2) = "Installation Database"
si.Property(3) = "PocketNT Test Package"
si.Property(4) = "PocketNT"
si.Property(7) = "Arm64;1033"
si.Property(9) = "{7E0C2B52-5B1D-4E0A-9D0B-5B0D6A1F0C13}"
si.Property(14) = 500
si.Property(15) = 0
si.Persist
db.Commit
WScript.Echo "package written"
