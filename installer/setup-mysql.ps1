# Requires Windows PowerShell 5.1, elevation, and an extracted MySQL 8.4 x64 distribution.
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)][string]$MySqlHome,
    [Parameter(Mandatory = $true)][string]$DataDir,
    [Parameter(Mandatory = $true)][ValidatePattern('^[A-Za-z][A-Za-z0-9_-]{0,59}$')][string]$ServiceName,
    [Parameter(Mandatory = $true)][ValidateRange(1, 65535)][int]$Port,
    [ValidateSet('persian_learning_app_team')][string]$DatabaseName = 'persian_learning_app_team',
    [Parameter(Mandatory = $true)][string]$SqlListPath,
    [Parameter(Mandatory = $true)][string]$ConfigPath
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$utf8 = New-Object System.Text.UTF8Encoding($false, $true)
$latin1 = [Text.Encoding]::GetEncoding(28591)
$appUser = 'persian_app'
$rootOptions = $null
$appOptions = $null
$mutex = $null
$ownsMutex = $false

function Write-Atomic([string]$Path, [string]$Text, [Text.Encoding]$Encoding) {
    $temporary = "$Path.tmp-$([Guid]::NewGuid().ToString('N'))"
    $backup = "$temporary.bak"
    try {
        [IO.File]::WriteAllText($temporary, $Text, $Encoding)
        if ([IO.File]::Exists($Path)) {
            [IO.File]::Replace($temporary, $Path, $backup)
        } else {
            [IO.File]::Move($temporary, $Path)
        }
    } finally {
        if ([IO.File]::Exists($temporary)) { [IO.File]::Delete($temporary) }
        if ([IO.File]::Exists($backup) -and [IO.File]::Exists($Path)) {
            [IO.File]::Delete($backup)
        }
    }
}

function New-Password {
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        $bytes = New-Object byte[] 24
        $rng.GetBytes($bytes)
        return 'Aa9!' + [BitConverter]::ToString($bytes).Replace('-', '')
    } finally {
        $rng.Dispose()
    }
}

function Invoke-MySqlClient([string]$Options, [string]$Sql, [switch]$AllowExpired, [switch]$SelectDatabase) {
    $argsText = '--defaults-file="' + $Options + '" --no-login-paths --batch --binary-mode --skip-reconnect --skip-column-names --default-character-set=utf8mb4 --connect-timeout=5'
    if ($AllowExpired) { $argsText += ' --connect-expired-password' }
    if ($SelectDatabase) { $argsText += " --database=$DatabaseName" }
    $process = New-Object Diagnostics.Process
    $process.StartInfo.FileName = $mysql
    $process.StartInfo.Arguments = $argsText
    $process.StartInfo.UseShellExecute = $false
    $process.StartInfo.CreateNoWindow = $true
    $process.StartInfo.RedirectStandardInput = $true
    $process.StartInfo.RedirectStandardOutput = $true
    $process.StartInfo.RedirectStandardError = $true
    try {
        [void]$process.Start()
        $stdout = $process.StandardOutput.ReadToEndAsync()
        $stderr = $process.StandardError.ReadToEndAsync()
        try {
            $inputBytes = $utf8.GetBytes($Sql + "`n")
            $process.StandardInput.BaseStream.Write($inputBytes, 0, $inputBytes.Length)
        } catch [IO.IOException] {
            # A client that failed to connect can close its input pipe early.
        } finally {
            $process.StandardInput.BaseStream.Close()
        }
        $process.WaitForExit()
        return [pscustomobject]@{
            Code = $process.ExitCode
            Text = $stdout.GetAwaiter().GetResult().Trim()
            ErrorText = $stderr.GetAwaiter().GetResult()
        }
    } finally {
        $process.Dispose()
    }
}

function Write-ClientOptions([string]$Path, [string]$User, [string]$Password) {
    $escapedPassword = $Password.Replace('\', '\\').Replace('"', '\"')
    Write-Atomic $Path ("[client]`nhost=127.0.0.1`nport=$Port`nprotocol=TCP`nuser=$User`npassword=`"$escapedPassword`"`n") $utf8
}

function Invoke-RequiredSql([string]$Sql, [string]$Step, [switch]$SelectDatabase) {
    $result = Invoke-MySqlClient $rootOptions $Sql -SelectDatabase:$SelectDatabase
    if ($result.Code -ne 0) {
        # Avoid printing SQL text or credentials from a native error message.
        $code = [regex]::Match($result.ErrorText, 'ERROR [0-9]+').Value
        throw "$Step failed ($code). Check the MySQL error log for this instance."
    }
    return $result.Text
}

function Protect-InstanceDirectory([string]$Path) {
    $acl = New-Object Security.AccessControl.DirectorySecurity
    $acl.SetAccessRuleProtection($true, $false)
    foreach ($sidText in @('S-1-5-18', 'S-1-5-32-544')) {
        $sid = New-Object Security.Principal.SecurityIdentifier($sidText)
        $rule = New-Object Security.AccessControl.FileSystemAccessRule(
            $sid, 'FullControl', 'ContainerInherit,ObjectInherit', 'None', 'Allow')
        $acl.AddAccessRule($rule)
    }
    Set-Acl -LiteralPath $Path -AclObject $acl
}

try {
    $identity = [Security.Principal.WindowsIdentity]::GetCurrent()
    $principal = New-Object Security.Principal.WindowsPrincipal($identity)
    if (-not $principal.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)) {
        throw 'Run this installer as Administrator to register the MySQL service.'
    }

    $MySqlHome = [IO.Path]::GetFullPath($MySqlHome).TrimEnd('\')
    $DataDir = [IO.Path]::GetFullPath($DataDir).TrimEnd('\')
    $ConfigPath = [IO.Path]::GetFullPath($ConfigPath)
    $SqlListPath = [IO.Path]::GetFullPath($SqlListPath)
    $managedRoot = Join-Path ([Environment]::GetFolderPath('CommonApplicationData')) 'PersianLearning\MySQL'
    $instanceDir = Join-Path $managedRoot $ServiceName
    if ($DataDir -ine (Join-Path $instanceDir 'data')) {
        throw "Use the managed data directory: $instanceDir\data"
    }
    if ($MySqlHome -match '["\r\n]') { throw 'Invalid MySQL path.' }
    $allowedRoots = @($env:ProgramW6432, [Environment]::GetFolderPath('ProgramFiles')) |
    Where-Object { $_ } |
    ForEach-Object { $_.TrimEnd('\') + '\' }
$underProgramFiles = $false
foreach ($root in $allowedRoots) {
    if ($MySqlHome.StartsWith($root, [StringComparison]::OrdinalIgnoreCase)) { $underProgramFiles = $true }
}
if (-not $underProgramFiles) {
    throw "Install the MySQL service binaries under Program Files. MySqlHome=$MySqlHome Allowed=$($allowedRoots -join ', ')"
}

    $mysqld = Join-Path $MySqlHome 'bin\mysqld.exe'
    $mysql = Join-Path $MySqlHome 'bin\mysql.exe'
    foreach ($exe in @($mysqld, $mysql)) {
        if (-not [IO.File]::Exists($exe)) { throw "Bundled executable missing: $exe" }
    }

    $listRoot = [IO.Path]::GetDirectoryName($SqlListPath).TrimEnd('\') + '\'
    $entries = @([IO.File]::ReadAllLines($SqlListPath, $utf8) |
        ForEach-Object { $_.Trim() } | Where-Object { $_ -and -not $_.StartsWith('#') })
    if ($entries.Count -eq 0) { throw 'The SQL list is empty.' }
    $seen = @{}
    $migrations = @(foreach ($entry in $entries) {
        if ([IO.Path]::IsPathRooted($entry) -or $entry -notmatch '^[A-Za-z0-9_./\\-]+\.sql$') {
            throw "Invalid SQL list entry: $entry"
        }
        $path = [IO.Path]::GetFullPath((Join-Path $listRoot $entry))
        if (-not $path.StartsWith($listRoot, [StringComparison]::OrdinalIgnoreCase)) {
            throw "SQL file must be inside the SQL list folder: $entry"
        }
        $name = [IO.Path]::GetFileName($path)
        if ($seen.ContainsKey($name)) { throw "Duplicate migration file name: $name" }
        $seen[$name] = $true
        $sql = [IO.File]::ReadAllText($path, $utf8)
        if ($sql -match '(?im)^\s*(?:USE\s+(?!`?persian_learning_app_team`?\s*;)|DROP\s+(?:DATABASE|SCHEMA)\b|SOURCE\s+)') {
            throw "Unsupported database or command in migration: $name"
        }
        [pscustomobject]@{ Name = $name; Sql = $sql; Hash = (Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash }
    })

    $mutex = New-Object Threading.Mutex($false, "Global\PersianLearningMysql-$ServiceName")
    try { $ownsMutex = $mutex.WaitOne(0) } catch [Threading.AbandonedMutexException] { $ownsMutex = $true }
    if (-not $ownsMutex) { throw 'Another setup for this MySQL instance is running.' }

    $statePath = Join-Path $instanceDir 'instance.json'
    $myIni = Join-Path $instanceDir 'my.ini'
    $bootstrapLog = Join-Path $instanceDir 'bootstrap.log'
    $serverLog = Join-Path $instanceDir 'mysql-error.log'
    $service = Get-Service -Name $ServiceName -ErrorAction SilentlyContinue
    if ([IO.File]::Exists($statePath)) {
        $state = [IO.File]::ReadAllText($statePath, $utf8) | ConvertFrom-Json
        if ($state.MySqlHome -ine $MySqlHome -or $state.DataDir -ine $DataDir -or $state.Port -ne $Port) {
            throw 'Existing instance has a different MySQL location, data directory, or port. Reuse its original settings.'
        }
    } else {
        if ($service -or [IO.Directory]::Exists($instanceDir)) {
            throw 'An unmanaged service or data directory already exists. Setup will not take it over.'
        }
        [void][IO.Directory]::CreateDirectory($instanceDir)
        Protect-InstanceDirectory $instanceDir
        $state = [pscustomobject]@{
            MySqlHome = $MySqlHome
            DataDir = $DataDir
            Port = $Port
            RootPassword = New-Password
            AppPassword = New-Password
        }
        Write-Atomic $statePath ($state | ConvertTo-Json -Compress) $utf8
    }

    if ($service) {
        $imagePath = (Get-ItemProperty -LiteralPath "HKLM:\SYSTEM\CurrentControlSet\Services\$ServiceName" -Name ImagePath).ImagePath
        $expectedExe = '^\s*"?'+ [regex]::Escape($mysqld) + '"?\s'
        if ($imagePath -notmatch $expectedExe -or
            $imagePath -notmatch [regex]::Escape("--defaults-file=$myIni") -and
            $imagePath -notmatch [regex]::Escape("--defaults-file=`"$myIni`"")) {
            throw 'The existing Windows service does not point to this installer-managed instance.'
        }
    }

    if (-not $service -or $service.Status -ne 'Running') {
        $listeners = @(Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue)
        if ($listeners.Count -gt 0) { throw "MySQL port $Port is already in use. Setup will not connect to it." }
    }

    if (-not [IO.File]::Exists($myIni)) {
        $homeInIni = $MySqlHome.Replace('\', '/')
        $dataInIni = $DataDir.Replace('\', '/')
        $logInIni = $serverLog.Replace('\', '/')
        Write-Atomic $myIni @"
[mysqld]
basedir="$homeInIni"
datadir="$dataInIni"
port=$Port
bind-address=127.0.0.1
mysqlx=OFF
log-error="$logInIni"
character-set-server=utf8mb4
"@ $utf8
    }
    if (-not [IO.Directory]::Exists((Join-Path $DataDir 'mysql'))) {
        if ($service -or ([IO.Directory]::Exists($DataDir) -and @(Get-ChildItem -LiteralPath $DataDir -Force).Count -gt 0)) {
            throw 'MySQL data is incomplete. Setup will not reinitialize an existing data directory.'
        }
        & $mysqld "--defaults-file=$myIni" --initialize "--log-error=$bootstrapLog" --log-error-verbosity=3
        if ($LASTEXITCODE -ne 0 -or -not [IO.Directory]::Exists((Join-Path $DataDir 'mysql'))) {
            throw 'MySQL initialization failed. Check bootstrap.log in the protected instance folder.'
        }
    }
    if (-not $service) {
        & $mysqld --install $ServiceName "--defaults-file=$myIni"
        if ($LASTEXITCODE -ne 0) { throw 'MySQL Windows service registration failed.' }
    }
    if (-not $service -or $service.Status -ne 'Running') { Start-Service -Name $ServiceName }

    $rootOptions = Join-Path $instanceDir ("root-" + [Guid]::NewGuid().ToString('N') + '.ini')
    Write-ClientOptions $rootOptions 'root' $state.RootPassword
    $login = $null
    for ($attempt = 0; $attempt -lt 40; $attempt++) {
        $login = Invoke-MySqlClient $rootOptions 'SELECT @@datadir;'
        if ($login.Code -eq 0) { break }
        if ($login.ErrorText -match 'ERROR (1045|1820)\b') { break }
        Start-Sleep -Milliseconds 500
    }
    if ($login.Code -ne 0 -and ($login.ErrorText -match 'ERROR (1045|1820)\b') -and [IO.File]::Exists($bootstrapLog)) {
        $bootstrapText = [IO.File]::ReadAllText($bootstrapLog, $utf8)
        $temporary = [regex]::Match($bootstrapText, '(?m)temporary password is generated for root@localhost:\s*(\S+)')
        if (-not $temporary.Success) { throw 'MySQL bootstrap password was not found.' }
        Write-ClientOptions $rootOptions 'root' $temporary.Groups[1].Value
        $reset = Invoke-MySqlClient $rootOptions "ALTER USER 'root'@'localhost' IDENTIFIED BY '$($state.RootPassword)';" -AllowExpired
        if ($reset.Code -ne 0) { throw 'Could not set the MySQL administrator password.' }
        Write-ClientOptions $rootOptions 'root' $state.RootPassword
        $login = Invoke-MySqlClient $rootOptions 'SELECT @@datadir;'
    }
    if ($login.Code -ne 0) { throw 'Could not log in to the installer-managed MySQL service.' }
    if ([IO.Path]::GetFullPath($login.Text).TrimEnd('\', '/') -ine $DataDir) {
        throw 'The MySQL listener belongs to a different data directory. No schema changes were made.'
    }
    if ([IO.File]::Exists($bootstrapLog)) { [IO.File]::Delete($bootstrapLog) }

    $database = '`' + $DatabaseName + '`'
    $history = "$database._installer_migrations"
    [void](Invoke-RequiredSql @"
CREATE DATABASE IF NOT EXISTS $database CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE TABLE IF NOT EXISTS $history (
    filename VARCHAR(255) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    sha256 CHAR(64) CHARACTER SET ascii NOT NULL,
    status VARCHAR(10) NOT NULL
);
"@ 'Create install metadata')
    $partial = Invoke-RequiredSql "SELECT filename FROM $history WHERE status <> 'applied' LIMIT 1;" 'Read migration status'
    if ($partial) { throw "A previous install did not finish migration $partial. Review it before retrying; existing data has been preserved." }

    foreach ($migration in $migrations) {
        $name = $migration.Name
        $hash = $migration.Hash
        $savedHash = Invoke-RequiredSql "SELECT sha256 FROM $history WHERE filename='$name';" "Read migration $name"
        if ($savedHash) {
            if ($savedHash -ne $hash) { throw "Already applied migration changed: $name. Add a new migration instead." }
            continue
        }
        [void](Invoke-RequiredSql "INSERT INTO $history (filename,sha256,status) VALUES ('$name','$hash','started');" "Record migration $name")
        [void](Invoke-RequiredSql $migration.Sql "Apply migration $name" -SelectDatabase)
        [void](Invoke-RequiredSql "UPDATE $history SET status='applied' WHERE filename='$name';" "Complete migration $name")
        Write-Host "Applied $name"
    }

    [void](Invoke-RequiredSql @"
CREATE USER IF NOT EXISTS '$appUser'@'127.0.0.1' IDENTIFIED BY '$($state.AppPassword)';
GRANT SELECT, INSERT, UPDATE, DELETE ON $database.* TO '$appUser'@'127.0.0.1';
"@ 'Configure application account')

    $appOptions = Join-Path $instanceDir ("app-" + [Guid]::NewGuid().ToString('N') + '.ini')
    Write-ClientOptions $appOptions $appUser $state.AppPassword
    $appTest = Invoke-MySqlClient $appOptions 'SELECT 1;' -SelectDatabase
    if ($appTest.Code -ne 0 -or $appTest.Text -ne '1') { throw 'Application database login did not pass.' }

    [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($ConfigPath))
    $existing = @()
    if ([IO.File]::Exists($ConfigPath)) {
        $existing = @([IO.File]::ReadAllLines($ConfigPath, $latin1) |
            Where-Object { $_ -notmatch '^\s*db\.(url|user|password)(?:\s|[:=]|$)' })
    }
    $url = "jdbc:mysql://127.0.0.1:${Port}/$DatabaseName" +
        '?useUnicode=true&characterEncoding=UTF-8&serverTimezone=UTC&allowPublicKeyRetrieval=true'
    $newLines = $existing + @("db.url=$url", "db.user=$appUser", "db.password=$($state.AppPassword)")
    Write-Atomic $ConfigPath (($newLines -join "`r`n") + "`r`n") $latin1
    Write-Host "MySQL setup completed for $ServiceName on port $Port."
} catch {
    [Console]::Error.WriteLine($_.Exception.Message)
    exit 1
} finally {
    foreach ($secretFile in @($rootOptions, $appOptions)) {
        if ($secretFile -and [IO.File]::Exists($secretFile)) { [IO.File]::Delete($secretFile) }
    }
    if ($ownsMutex) { $mutex.ReleaseMutex() }
    if ($mutex) { $mutex.Dispose() }
}
