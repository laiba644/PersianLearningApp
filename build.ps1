$ErrorActionPreference = 'Stop'

function Build-Jar {
    param(
        [string]$Name,
        [string[]]$Sources,
        [string[]]$Dependencies = @(),
        [string]$MainClass,
        [string]$RuntimeClassPath
    )

    $classes = (New-Item -ItemType Directory -Path (Join-Path $buildDirectory $Name)).FullName
    $sourceFiles = Get-ChildItem -LiteralPath $Sources -Filter '*.java' -File -Recurse
    $classPath = (@($classes) + $Dependencies) -join [IO.Path]::PathSeparator

    Write-Host "Compiling $Name"
    & $javac --release 8 -encoding UTF-8 -sourcepath $classes -classpath $classPath `
        -d $classes $sourceFiles.FullName
    if ($LASTEXITCODE -ne 0) {
        throw "Compilation failed for $Name. Use a JDK that supports javac --release 8."
    }

    $jarPath = Join-Path $buildDirectory "$Name.jar"
    if ($MainClass) {
        $manifest = Join-Path $buildDirectory "$Name.mf"
        @('Manifest-Version: 1.0', "Main-Class: $MainClass", "Class-Path: $RuntimeClassPath", '') |
            Set-Content -LiteralPath $manifest -Encoding ascii
        & $jar cfm $jarPath $manifest -C $classes .
    } else {
        & $jar cf $jarPath -C $classes .
    }
    if ($LASTEXITCODE -ne 0) {
        throw "JAR creation failed for $Name."
    }
}

$javac = (Get-Command javac -CommandType Application | Select-Object -First 1).Source
$jar = (Get-Command jar -CommandType Application | Select-Object -First 1).Source
$sourceRoot = Join-Path $PSScriptRoot 'src/main/java/edu/persianlearningapp'
$driverName = 'mysql-connector-j-8.4.0.jar'
$driver = Join-Path $PSScriptRoot "lib/$driverName"
if (-not (Test-Path -LiteralPath $driver -PathType Leaf)) {
    throw "Add $driverName to lib/ before building. See lib/README.txt."
}

$target = New-Item -ItemType Directory -Force -Path (Join-Path $PSScriptRoot 'target')
if ($target.Attributes -band [IO.FileAttributes]::ReparsePoint) {
    throw 'The target/ build directory must be inside the workspace.'
}
$buildDirectory = (New-Item -ItemType Directory -Path (Join-Path $target.FullName "wp4-$([Guid]::NewGuid())")).FullName

try {
    Build-Jar -Name 'shared-contract' -Sources (Join-Path $sourceRoot 'shared')
    $sharedJar = Join-Path $buildDirectory 'shared-contract.jar'

    # Each application gets its own copy of the local observer types.
    $serverSources = @('server', 'business', 'dao', 'observer', 'DTO') |
        ForEach-Object { Join-Path $sourceRoot $_ }
    Build-Jar -Name 'server' -Sources $serverSources -Dependencies $sharedJar `
        -MainClass 'edu.persianlearningapp.server.BusinessServer' `
        -RuntimeClassPath "shared-contract.jar lib/$driverName"

    $clientSources = @('client', 'presentation', 'observer', 'DTO/LearningEventDTO.java', 'App.java') |
        ForEach-Object { Join-Path $sourceRoot $_ }
    Build-Jar -Name 'client' -Sources $clientSources -Dependencies $sharedJar `
        -MainClass 'edu.persianlearningapp.client.ClientMain' -RuntimeClassPath 'shared-contract.jar'

    $distribution = (New-Item -ItemType Directory -Force -Path (Join-Path $PSScriptRoot 'dist')).FullName
    $distributionLib = (New-Item -ItemType Directory -Force -Path (Join-Path $distribution 'lib')).FullName
    Copy-Item -LiteralPath $driver -Destination $distributionLib -Force
    foreach ($name in @('shared-contract', 'server', 'client')) {
        Copy-Item -LiteralPath (Join-Path $buildDirectory "$name.jar") -Destination $distribution -Force
    }
    Write-Host "Built client.jar, server.jar, and shared-contract.jar in $distribution"
} finally {
    $resolvedBuildDirectory = (Resolve-Path -LiteralPath $buildDirectory).ProviderPath
    if ([IO.Path]::GetDirectoryName($resolvedBuildDirectory) -eq $target.FullName) {
        Remove-Item -LiteralPath $resolvedBuildDirectory -Recurse -Force
    }
}
