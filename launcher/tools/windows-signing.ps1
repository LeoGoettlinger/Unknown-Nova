# Native Authenticode packaging gate. No Smart App Control/Defender policy changes.
[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidateSet('Prepare','Verify','Cleanup')][string]$Mode,
    [Parameter(Mandatory)][string]$StateDirectory,
    [string]$BundleDirectory = 'launcher/target/release'
)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
$state = [IO.Path]::GetFullPath($StateDirectory)
$identityFile = Join-Path $state 'signer-thumbprint.txt'

if ($Mode -eq 'Prepare') {
    if (Test-Path $state) { throw 'Signing state must be a new directory' }
    $expected = $env:NOVA_WINDOWS_SIGNING_THUMBPRINT
    if (-not $expected -or $expected -cnotmatch '^[A-Fa-f0-9]{40}$') { throw 'Pinned CA-issued code-signing thumbprint is required' }
    if (-not $env:NOVA_WINDOWS_PFX_BASE64 -or -not $env:NOVA_WINDOWS_PFX_PASSWORD) { throw 'CA-issued Windows signing credentials are not configured; refusing unsigned fallback' }
    if (Test-Path "Cert:\CurrentUser\My\$expected") { throw 'Refusing to overwrite a pre-existing signing identity' }
    $bytes = $null
    $cert = $null
    $added = $false
    try {
        $bytes = [Convert]::FromBase64String($env:NOVA_WINDOWS_PFX_BASE64)
        if ($bytes.Length -gt 1048576) { throw 'Unexpectedly large PFX' }
        # Validate in memory first; never persist an untrusted/wrong certificate's private key.
        $flags = [Security.Cryptography.X509Certificates.X509KeyStorageFlags]::EphemeralKeySet
        $cert = [Security.Cryptography.X509Certificates.X509Certificate2]::new($bytes,$env:NOVA_WINDOWS_PFX_PASSWORD,$flags)
        if ($cert.Thumbprint -ine $expected -or -not $cert.HasPrivateKey) { throw 'PFX does not match the pinned signing identity or lacks private key' }
        if ($cert.Subject -eq $cert.Issuer) { throw 'Self-signed certificates are not accepted for trusted Windows packages' }
        $now = [DateTime]::UtcNow
        if ($cert.NotBefore.ToUniversalTime() -gt $now -or $cert.NotAfter.ToUniversalTime() -le $now.AddDays(1)) { throw 'Signing certificate expired, not yet valid or expires within a day' }
        $usage = @($cert.Extensions | Where-Object { $_.Oid.Value -eq '2.5.29.37' } | ForEach-Object { $_.EnhancedKeyUsages | ForEach-Object { $_.Value } })
        if ('1.3.6.1.5.5.7.3.3' -notin $usage) { throw 'Explicit Code Signing EKU is required' }
        $chain = [Security.Cryptography.X509Certificates.X509Chain]::new()
        try {
            $chain.ChainPolicy.RevocationMode = [Security.Cryptography.X509Certificates.X509RevocationMode]::Online
            $chain.ChainPolicy.UrlRetrievalTimeout = [TimeSpan]::FromSeconds(30)
            $chain.ChainPolicy.ApplicationPolicy.Add([Security.Cryptography.Oid]::new('1.3.6.1.5.5.7.3.3'))
            if (-not $chain.Build($cert)) { throw 'Signing identity did not pass the runner trust-chain/revocation validation' }
        } finally { $chain.Dispose() }
        New-Item -ItemType Directory -Path $state | Out-Null
        # Record only public identity before adding, so always-run cleanup can find it.
        [IO.File]::WriteAllText($identityFile,$cert.Thumbprint)
        $store = [Security.Cryptography.X509Certificates.X509Store]::new('My','CurrentUser')
        $persistent = $null
        try {
            $store.Open('ReadWrite')
            $flags = [Security.Cryptography.X509Certificates.X509KeyStorageFlags]::UserKeySet -bor [Security.Cryptography.X509Certificates.X509KeyStorageFlags]::PersistKeySet
            $persistent = [Security.Cryptography.X509Certificates.X509Certificate2]::new($bytes,$env:NOVA_WINDOWS_PFX_PASSWORD,$flags)
            $store.Add($persistent); $added = $true
        } finally { $store.Close(); if ($null -ne $persistent) { $persistent.Dispose() } }
        $config = @{bundle=@{createUpdaterArtifacts=$false;windows=@{certificateThumbprint=$cert.Thumbprint;digestAlgorithm='sha256';timestampUrl='https://timestamp.digicert.com';tsp=$true}}}
        [IO.File]::WriteAllText((Join-Path $state 'tauri-signing.json'),($config | ConvertTo-Json -Depth 6))
    } finally {
        if ($null -ne $bytes) { [Array]::Clear($bytes,0,$bytes.Length) }
        if ($null -ne $cert) { $cert.Dispose() }
        # Never leave PFX material in environment of a subsequent command.
        Remove-Item Env:NOVA_WINDOWS_PFX_BASE64 -ErrorAction SilentlyContinue
        Remove-Item Env:NOVA_WINDOWS_PFX_PASSWORD -ErrorAction SilentlyContinue
        if (-not $added -and (Test-Path $identityFile)) { Remove-Item $identityFile }
    }
    return
}

if (-not (Test-Path $identityFile -PathType Leaf)) {
    if ($Mode -eq 'Cleanup') { return }
    throw 'No prepared signing identity; refusing to label packages signed'
}
$thumbprint = [IO.File]::ReadAllText($identityFile)
if ($thumbprint -cnotmatch '^[A-F0-9]{40}$') { throw 'Invalid signing identity state' }
if ($Mode -eq 'Cleanup') {
    $path = "Cert:\CurrentUser\My\$thumbprint"
    if (Test-Path $path) { Remove-Item -LiteralPath $path -DeleteKey -Force }
    Remove-Item -LiteralPath $state -Recurse -Force
    return
}

$root = [IO.Path]::GetFullPath($BundleDirectory)
$binary = Join-Path $root 'unknown-nova-launcher.exe'
$installers = @(Get-ChildItem (Join-Path $root 'bundle/nsis') -Filter '*-setup.exe' -File)
if (-not (Test-Path $binary -PathType Leaf) -or $installers.Count -ne 1) { throw 'Expected one production launcher and one NSIS installer' }
$files = @((Get-Item $binary),$installers[0])
$report = foreach ($file in $files) {
    if ($file.LinkType) { throw 'Refusing linked package output' }
    $signature = Get-AuthenticodeSignature -LiteralPath $file.FullName
    if ($signature.Status -ne 'Valid' -or $null -eq $signature.SignerCertificate -or $signature.SignerCertificate.Thumbprint -ine $thumbprint) { throw 'Invalid/missing Authenticode signature or wrong publisher' }
    if ($null -eq $signature.TimeStamperCertificate) { throw 'Trusted timestamp missing; refusing un-timestamped package' }
    # Verify using the Windows SDK Authenticode policy as well, not a manifest claim.
    & signtool.exe verify /pa /all /tw $file.FullName
    if ($LASTEXITCODE -ne 0) { throw 'Windows SDK signature verification failed' }
    @{name=$file.Name;sha256=(Get-FileHash -LiteralPath $file.FullName -Algorithm SHA256).Hash.ToLowerInvariant();signer=$thumbprint;timestamped=$true}
}
$report | ConvertTo-Json -Depth 4 | Set-Content (Join-Path $state 'authenticode-report.json') -Encoding utf8
Write-Host 'Both production EXE and installer passed Authenticode verification; Smart App Control reputation remains a separate Windows decision.'
