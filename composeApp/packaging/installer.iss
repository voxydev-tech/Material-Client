; Установщик Material Client (Inno Setup 6.6+): на языке системы и с тёмной темой.
#ifndef AppVersion
  #define AppVersion "0.0.0"
#endif

[Setup]
AppId=MaterialClient
AppName=Material Client
AppVersion={#AppVersion}
AppPublisher=Material Client
; Установка без прав администратора.
PrivilegesRequired=lowest
DefaultDirName={localappdata}\Programs\Material Client
DisableProgramGroupPage=yes
DisableDirPage=no
; dynamic: тёмный или светлый вид, как в настройках Windows.
WizardStyle=modern dynamic
SetupIconFile=icon.ico
UninstallDisplayIcon={app}\Material Client.exe
OutputDir=..\build\installer
OutputBaseFilename=MaterialClient-Setup-{#AppVersion}
Compression=lzma2
SolidCompression=yes
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
CloseApplications=yes

[Languages]
Name: "russian"; MessagesFile: "compiler:Languages\Russian.isl"
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"

[Files]
Source: "..\build\compose\binaries\main\app\Material Client\*"; DestDir: "{app}"; Flags: recursesubdirs ignoreversion

[Icons]
Name: "{autoprograms}\Material Client"; Filename: "{app}\Material Client.exe"
Name: "{autodesktop}\Material Client"; Filename: "{app}\Material Client.exe"; Tasks: desktopicon

[Run]
Filename: "{app}\Material Client.exe"; Description: "{cm:LaunchProgram,Material Client}"; Flags: nowait postinstall skipifsilent

[Code]
// Старые версии ставились через MSI. Убираем их, чтобы не было двух копий.
// Сборки и настройки лежат в папке .material-client и не затрагиваются.
function MsiEnumRelatedProducts(UpgradeCode: String; Reserved, Index: Cardinal; ProductCode: String): Cardinal;
  external 'MsiEnumRelatedProductsW@msi.dll stdcall';

function PrepareToInstall(var NeedsRestart: Boolean): String;
var
  Code: String;
  ResultCode: Integer;
begin
  Result := '';
  Code := StringOfChar(' ', 39);
  if MsiEnumRelatedProducts('{6F1F6D0C-3A52-4D1B-9A1E-7B5C2D9E4A10}', 0, 0, Code) = 0 then
    Exec(ExpandConstant('{sys}\msiexec.exe'), '/x ' + Copy(Code, 1, 38) + ' /passive /norestart',
      '', SW_SHOW, ewWaitUntilTerminated, ResultCode);
end;
