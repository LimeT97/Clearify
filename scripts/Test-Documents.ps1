[CmdletBinding()]
param()
$ErrorActionPreference = 'Stop'
$projectDirectory = Split-Path -Parent $PSScriptRoot
$containerName = 'clearify-tika-tests-' + [guid]::NewGuid().ToString('N')
$image = 'apache/tika:4.2.0@sha256:0f0fbd7f053a2a9941b816ce6d6974493f5527f40c4d3491f9c2cecec30e612c'
$previousUrl = $env:CLEARIFY_TIKA_TEST_URL
$configPath = Join-Path $projectDirectory 'docker/tika-config.json'
$started = $false
try {
    & docker run --detach --name $containerName --memory 1g -v "${configPath}:/tika-config.json:ro" -p '127.0.0.1::9998' $image -c /tika-config.json | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Unable to start isolated Tika parser.' }
    $started = $true
    $binding = (& docker port $containerName '9998/tcp').Trim()
    if ($binding -notmatch '^127\.0\.0\.1:(\d+)$') { throw 'Unexpected Tika test port mapping.' }
    $env:CLEARIFY_TIKA_TEST_URL = 'http://127.0.0.1:' + $Matches[1]
    $ready = $false
    for ($attempt = 0; $attempt -lt 45; $attempt++) {
        try {
            $version = Invoke-WebRequest -Uri ($env:CLEARIFY_TIKA_TEST_URL + '/version') -TimeoutSec 2
            if ($version.StatusCode -eq 200) { $ready = $true; break }
        } catch { Start-Sleep -Seconds 1 }
    }
    if (-not $ready) { & docker logs --tail 15 $containerName; throw 'Tika parser did not become ready.' }
    Push-Location -LiteralPath $projectDirectory
    try {
        & .\mvnw.cmd --batch-mode --no-transfer-progress '-Dtest=TikaLiveDocumentTests' test
        if ($LASTEXITCODE -ne 0) { throw 'Real document extraction verification failed.' }
    } finally { Pop-Location }
} finally {
    if ($started) { & docker rm --force $containerName | Out-Null }
    $env:CLEARIFY_TIKA_TEST_URL = $previousUrl
}
