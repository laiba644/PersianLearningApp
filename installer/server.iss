; Compile after building dist\server and extracting the Java 8 JRE.
; PERSIAN_MYSQL_HOME can point to an existing extracted Windows x64 MySQL 8.4 bundle.
#ifndef JreDir
  #define JreDir AddBackslash(SourcePath) + "bundles\jre"
#endif
#ifndef MySqlDir
  #define MySqlDir GetEnv("PERSIAN_MYSQL_HOME")
#endif
#if MySqlDir == ""
  #undef MySqlDir
  #define MySqlDir AddBackslash(SourcePath) + "bundles\mysql"
#endif
#define ServerDist AddBackslash(SourcePath) + "..\dist\server"

#if !FileExists(JreDir + "\bin\java.exe")
  #error "Expected installer\bundles\jre\bin\java.exe."
#endif
#if !FileExists(MySqlDir + "\bin\mysqld.exe") || !FileExists(MySqlDir + "\bin\mysql.exe")
  #error "Set PERSIAN_MYSQL_HOME to the full extracted MySQL 8.4 Windows x64 bundle."
#endif
#if !FileExists(ServerDist + "\server.jar") || !FileExists(ServerDist + "\shared-contract.jar")
  #error "Build dist\server\server.jar and dist\server\shared-contract.jar first."
#endif

[Setup]
AppId=PersianLearningDistributedServer
AppName=Persian Learning Server
AppVersion=5.0.0
DefaultDirName={autopf}\Persian Learning Server
UsePreviousAppDir=no
DefaultGroupName=Persian Learning Server
DisableDirPage=yes
PrivilegesRequired=admin
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
OutputDir=..\dist\installers
OutputBaseFilename=ServerSetup
Compression=lzma2/normal
SolidCompression=yes
WizardStyle=modern

[Files]
Source: "{#ServerDist}\server.jar"; DestDir: "{app}"; Flags: ignoreversion
Source: "{#ServerDist}\shared-contract.jar"; DestDir: "{app}"; Flags: ignoreversion
Source: "{#ServerDist}\lib\mysql-connector-j-8.4.0.jar"; DestDir: "{app}\lib"; Flags: ignoreversion
Source: "{#JreDir}\*"; DestDir: "{app}\jre"; Flags: ignoreversion recursesubdirs createallsubdirs
; Preserve existing MySQL binaries during reinstall, including when the database is running.
Source: "{#MySqlDir}\*"; DestDir: "{app}\mysql"; Flags: onlyifdoesntexist recursesubdirs createallsubdirs
Source: "setup-mysql.ps1"; DestDir: "{app}\setup"; Flags: ignoreversion
Source: "server-migrations.txt"; DestDir: "{app}\setup"; Flags: ignoreversion
Source: "..\database\schema.sql"; DestDir: "{app}\setup\database"; Flags: ignoreversion
Source: "..\database\iteration2_migration.sql"; DestDir: "{app}\setup\database"; Flags: ignoreversion
Source: "..\database\uc5_option_smallint_migration.sql"; DestDir: "{app}\setup\database"; Flags: ignoreversion
Source: "..\database\uc9_persian_typing_migration.sql"; DestDir: "{app}\setup\database"; Flags: ignoreversion
Source: "..\wp02_chapter_revision.sql"; DestDir: "{app}\setup"; Flags: ignoreversion

[Icons]
Name: "{group}\Start Persian Learning Server"; Filename: "{app}\jre\bin\java.exe"; Parameters: "-jar ""{app}\server.jar"" ""{app}\config\server.properties"""; WorkingDir: "{app}"

[UninstallRun]
Filename: "{sys}\sc.exe"; Parameters: "stop PersianLearningMySQLServer"; Flags: runhidden; RunOnceId: "StopServerMySQL"; Check: OwnsDatabaseService
Filename: "{app}\mysql\bin\mysqld.exe"; Parameters: "--remove PersianLearningMySQLServer"; Flags: runhidden; RunOnceId: "RemoveServerMySQL"; Check: OwnsDatabaseService

[Code]
const
  DatabaseService = 'PersianLearningMySQLServer';
  DatabasePort = '3318';

var
  EndpointPage: TInputQueryWizardPage;

function OwnsDatabaseService: Boolean;
begin
  Result := FileExists(ExpandConstant('{app}\config\server.properties'));
end;

function ValidIPv4(Value: String): Boolean;
var
  Parts, Digits, Number, Index: Integer;
  Character: Char;
begin
  Result := False;
  Parts := 0;
  Digits := 0;
  Number := 0;
  Value := Value + '.';
  for Index := 1 to Length(Value) do
  begin
    Character := Value[Index];
    if Character = '.' then
    begin
      if (Digits = 0) or (Number > 255) then Exit;
      Parts := Parts + 1;
      Digits := 0;
      Number := 0;
    end
    else
    begin
      if (Character < '0') or (Character > '9') then Exit;
      Digits := Digits + 1;
      if Digits > 3 then Exit;
      Number := Number * 10 + Ord(Character) - Ord('0');
    end;
  end;
  Result := Parts = 4;
end;

procedure InitializeWizard;
begin
  EndpointPage := CreateInputQueryPage(wpSelectDir, 'RMI server address',
    'Enter the IPv4 address the client will use.',
    'Keep 127.0.0.1 for local testing or enter the server laptop''s Wi-Fi IPv4 for a LAN connection.');
  EndpointPage.Add('Server IPv4:', False);
  EndpointPage.Values[0] := '127.0.0.1';
end;

function NextButtonClick(CurPageID: Integer): Boolean;
begin
  Result := True;
  if (CurPageID = EndpointPage.ID) and not ValidIPv4(Trim(EndpointPage.Values[0])) then
  begin
    MsgBox('Enter a valid IPv4 address, for example 127.0.0.1.', mbError, MB_OK);
    Result := False;
  end;
end;

procedure CurStepChanged(CurStep: TSetupStep);
var
  ResultCode: Integer;
  ConfigPath, SetupDir, Parameters, EndpointLines: String;
begin
  if CurStep <> ssPostInstall then Exit;

  SetupDir := ExpandConstant('{app}\setup');
  ConfigPath := ExpandConstant('{app}\config\server.properties');

  WizardForm.StatusLabel.Caption := 'Preparing the MySQL database...';
  Parameters := '-NoProfile -NonInteractive -ExecutionPolicy Bypass -File ' +
    AddQuotes(SetupDir + '\setup-mysql.ps1') +
    ' -MySqlHome ' + AddQuotes(ExpandConstant('{app}\mysql')) +
    ' -DataDir ' + AddQuotes(ExpandConstant('{commonappdata}\PersianLearning\MySQL\' + DatabaseService + '\data')) +
    ' -ServiceName ' + DatabaseService + ' -Port ' + DatabasePort +
    ' -SqlListPath ' + AddQuotes(SetupDir + '\server-migrations.txt') +
    ' -ConfigPath ' + AddQuotes(ConfigPath);

  Log('Starting MySQL setup script.');
  if not ExecAndLogOutput(
      ExpandConstant('{sys}\WindowsPowerShell\v1.0\powershell.exe'),
      Parameters, SetupDir, SW_SHOWNORMAL, ewWaitUntilTerminated, ResultCode, nil) then
    RaiseException('Could not start the MySQL setup script: ' + SysErrorMessage(ResultCode));

  Log('MySQL setup script exit code: ' + IntToStr(ResultCode));
  if ResultCode <> 0 then
    RaiseException('MySQL setup failed (exit code ' + IntToStr(ResultCode) + ').');

  { Properties.load takes the last value for duplicate keys. Save one endpoint
    on the first install and preserve the existing endpoint on reinstall. }
  if not FileExists(ExpandConstant('{app}\config\endpoint-configured')) then
  begin
    EndpointLines := 'rmi.host=' + Trim(EndpointPage.Values[0]) + #13#10 +
      'rmi.registryPort=1099' + #13#10 + 'rmi.exportPort=1100' + #13#10 +
      'rmi.serviceName=PersianLearning' + #13#10;

    if not SaveStringToFile(ConfigPath, EndpointLines, True) then
      RaiseException('Could not write the RMI server address.');

    if not SaveStringToFile(
        ExpandConstant('{app}\config\endpoint-configured'), 'configured', False) then
      RaiseException('Could not save the endpoint configuration marker.');
  end;
end;