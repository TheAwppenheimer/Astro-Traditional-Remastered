param(
    [Parameter(Mandatory)] [string] $UnsignedApk,
    [Parameter(Mandatory)] [string] $Keystore,
    [Parameter(Mandatory)] [string] $PasswordFile,
    [Parameter(Mandatory)] [string] $OutputApk,
    [string] $KeyAlias = 'astro'
)
$ErrorActionPreference = 'Stop'
$tools = Join-Path $env:ANDROID_HOME 'build-tools/35.0.0'
$scratch = New-Item -ItemType Directory -Path (Join-Path ([IO.Path]::GetTempPath()) ([guid]::NewGuid()))
try {
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $resourceApk = Join-Path $scratch.FullName 'resources.apk'
    $alignedApk = Join-Path $scratch.FullName 'aligned.apk'
    Copy-Item -LiteralPath $UnsignedApk -Destination $resourceApk
    # AGP can emit an otherwise unused generated R class. WFF requires a resource-only package.
    $archive = [IO.Compression.ZipFile]::Open($resourceApk, [IO.Compression.ZipArchiveMode]::Update)
    try {
        foreach ($entry in @($archive.Entries | Where-Object { $_.FullName -match '^classes(?:[0-9]+)?\.dex$' })) {
            $entry.Delete()
        }
    } finally {
        $archive.Dispose()
    }
    & (Join-Path $tools 'zipalign.exe') -f 4 $resourceApk $alignedApk
    if ($LASTEXITCODE -ne 0) { throw 'zipalign failed' }
    & (Join-Path $tools 'apksigner.bat') sign --ks $Keystore --ks-key-alias $KeyAlias --ks-pass "file:$PasswordFile" --out $OutputApk $alignedApk
    if ($LASTEXITCODE -ne 0) { throw 'APK signing failed' }
    & (Join-Path $tools 'apksigner.bat') verify --verbose $OutputApk
    if ($LASTEXITCODE -ne 0) { throw 'APK signature verification failed' }
} finally {
    if ((Split-Path -Parent $scratch.FullName) -eq ([IO.Path]::GetTempPath().TrimEnd([IO.Path]::DirectorySeparatorChar))) {
        Get-ChildItem -LiteralPath $scratch.FullName -File | Remove-Item
        Remove-Item -LiteralPath $scratch.FullName
    }
}
