; Windows installer for Nakhla Get (Inno Setup 6.5+).
;
; Wraps the self-contained app image made by packaging/build-bundle.ps1 -Type app-image
; (build\dist\NakhlaGet: NakhlaGet.exe plus a trimmed Java runtime), so users need nothing else.
; Installs per user by default (no admin prompt), with an Arabic or English wizard.
;
;   iscc /DAppVersion=1.4.0 packaging\windows\NakhlaGet.iss
;
; Output: build\installer\NakhlaGet-Setup-<version>.exe
;
; Upgrades from Blazma Get (1.3.x and older): the AppId and the install folder stay the same, so
; this setup replaces that copy in place (same Uninstall entry) and the data in
; %USERPROFILE%\.blazma-get is kept as it is.

#define AppName "Nakhla Get"
#define AppExe "NakhlaGet.exe"
#define OldExe "BlazmaGet.exe"
#ifndef AppVersion
  #define AppVersion "1.4.0"
#endif
#ifndef SourceDir
  #define SourceDir "..\..\build\dist\NakhlaGet"
#endif

[Setup]
; Same GUID as the jpackage MSI upgrade code, so both describe one product. Never change it.
AppId={{A12CA387-15D1-4C11-AF72-8A2856CED1DE}
AppName={#AppName}
AppVersion={#AppVersion}
AppVerName={#AppName} {#AppVersion}
AppPublisher=Nakhla
AppPublisherURL=https://github.com/mr-kateba/Blazma-Get
AppSupportURL=https://github.com/mr-kateba/Blazma-Get/issues
AppUpdatesURL=https://github.com/mr-kateba/Blazma-Get/releases
VersionInfoVersion={#AppVersion}
VersionInfoDescription={#AppName} Setup
; The folder name of earlier releases, kept so upgrades land where the old copy is.
DefaultDirName={autopf}\BlazmaGet
UsePreviousAppDir=yes
DefaultGroupName={#AppName}
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
PrivilegesRequiredOverridesAllowed=dialog
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
OutputDir=..\..\build\installer
OutputBaseFilename=NakhlaGet-Setup-{#AppVersion}
SetupIconFile=..\icons\nakhla-get.ico
UninstallDisplayIcon={app}\{#AppExe}
UninstallDisplayName={#AppName}
LicenseFile=..\..\LICENSE
Compression=lzma2/max
SolidCompression=yes
WizardStyle=modern
ShowLanguageDialog=auto
CloseApplications=yes

[Languages]
Name: "arabic"; MessagesFile: "Arabic.isl"
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"

[InstallDelete]
; The program file and launcher settings of Blazma Get; the new ones are named NakhlaGet.
Type: files; Name: "{app}\{#OldExe}"
Type: files; Name: "{app}\app\BlazmaGet.cfg"
; Shortcuts of the old name.
Type: files; Name: "{autoprograms}\Blazma Get.lnk"
Type: files; Name: "{autodesktop}\Blazma Get.lnk"

[Files]
Source: "{#SourceDir}\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{autoprograms}\{#AppName}"; Filename: "{app}\{#AppExe}"
Name: "{autodesktop}\{#AppName}"; Filename: "{app}\{#AppExe}"; Tasks: desktopicon

[Run]
Filename: "{app}\{#AppExe}"; Description: "{cm:LaunchProgram,{#AppName}}"; Flags: nowait postinstall skipifsilent
; The in-app updater runs this setup with /VERYSILENT /RELAUNCH=1: start the app again afterwards.
Filename: "{app}\{#AppExe}"; Flags: nowait; Check: ShouldRelaunch

[UninstallRun]
; The app keeps running in the tray; stop it so its files can be removed.
Filename: "{sys}\taskkill.exe"; Parameters: "/F /IM {#AppExe}"; Flags: runhidden; RunOnceId: "StopNakhlaGet"
Filename: "{sys}\taskkill.exe"; Parameters: "/F /IM {#OldExe}"; Flags: runhidden; RunOnceId: "StopBlazmaGet"

[Registry]
; The app adds the start-on-login value itself. Setup only renames the value of Blazma Get (see
; [Code]) and removes both names on uninstall so Windows does not start a program that is gone.
Root: HKCU; Subkey: "Software\Microsoft\Windows\CurrentVersion\Run"; ValueType: none; ValueName: "NakhlaGet"; Flags: uninsdeletevalue dontcreatekey
Root: HKCU; Subkey: "Software\Microsoft\Windows\CurrentVersion\Run"; ValueType: none; ValueName: "BlazmaGet"; Flags: uninsdeletevalue dontcreatekey
; nakhla-get:// and blazma-get:// links start the app: the browser extension's "Open Nakhla Get"
; button uses them when the app is not running (blazma-get:// is kept for older extension copies).
; A second start only brings the running window to the front.
Root: HKCU; Subkey: "Software\Classes\nakhla-get"; ValueType: string; ValueName: ""; ValueData: "URL:Nakhla Get"; Flags: uninsdeletekey
Root: HKCU; Subkey: "Software\Classes\nakhla-get"; ValueType: string; ValueName: "URL Protocol"; ValueData: ""
Root: HKCU; Subkey: "Software\Classes\nakhla-get\DefaultIcon"; ValueType: string; ValueName: ""; ValueData: """{app}\{#AppExe}"",0"
Root: HKCU; Subkey: "Software\Classes\nakhla-get\shell\open\command"; ValueType: string; ValueName: ""; ValueData: """{app}\{#AppExe}"" ""%1"""
Root: HKCU; Subkey: "Software\Classes\blazma-get"; ValueType: string; ValueName: ""; ValueData: "URL:Nakhla Get"; Flags: uninsdeletekey
Root: HKCU; Subkey: "Software\Classes\blazma-get"; ValueType: string; ValueName: "URL Protocol"; ValueData: ""
Root: HKCU; Subkey: "Software\Classes\blazma-get\DefaultIcon"; ValueType: string; ValueName: ""; ValueData: """{app}\{#AppExe}"",0"
Root: HKCU; Subkey: "Software\Classes\blazma-get\shell\open\command"; ValueType: string; ValueName: ""; ValueData: """{app}\{#AppExe}"" ""%1"""

[Code]
const
  RunKey = 'Software\Microsoft\Windows\CurrentVersion\Run';

function ShouldRelaunch: Boolean;
begin
  Result := WizardSilent and (ExpandConstant('{param:RELAUNCH|0}') = '1');
end;

{ Start on login stays on after the upgrade: the BlazmaGet value becomes NakhlaGet, pointing at
  the new program file. Nothing is written when start on login was off. }
procedure CurStepChanged(CurStep: TSetupStep);
var
  Old: String;
begin
  if CurStep = ssPostInstall then
  begin
    if RegQueryStringValue(HKCU, RunKey, 'BlazmaGet', Old) then
    begin
      RegWriteStringValue(HKCU, RunKey, 'NakhlaGet', '"' + ExpandConstant('{app}\{#AppExe}') + '"');
      RegDeleteValue(HKCU, RunKey, 'BlazmaGet');
    end;
  end;
end;
