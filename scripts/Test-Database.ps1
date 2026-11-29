# Runs real PostgreSQL acceptance tests in a disposable, isolated database.
# Does not read .env, attach the application volume, or change running application containers.
[CmdletBinding()]
param()
$ErrorActionPreference = 'Stop'
$projectDirectory = Split-Path -Parent $PSScriptRoot
$containerName = 'clearify-spec-tests-' + [guid]::NewGuid().ToString('N')
$image = 'postgres:18-alpine@sha256:0115267ab5a509022df9319c77be365cef335adb71556c75f60f5360ee247e71'
$settingNames = @('POSTGRES_PASSWORD','CLEARIFY_DATABASE_TEST_URL','CLEARIFY_DATABASE_TEST_USER','CLEARIFY_DATABASE_TEST_PASSWORD')
$previousSettings = @{}
foreach ($settingName in $settingNames) { $previousSettings[$settingName] = [Environment]::GetEnvironmentVariable($settingName,'Process') }
$started = $false
try {
    $env:POSTGRES_PASSWORD = [guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
    & docker run --detach --rm --name $containerName --tmpfs /var/lib/postgresql:rw -e POSTGRES_DB=clearify_test -e POSTGRES_USER=clearify_test -e POSTGRES_PASSWORD -p '127.0.0.1::5432' $image | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Unable to start isolated PostgreSQL test container.' }
    $started = $true
    $ready = $false
    for ($attempt = 0; $attempt -lt 30; $attempt++) {
        & docker exec $containerName pg_isready -U clearify_test -d clearify_test *> $null
        if ($LASTEXITCODE -eq 0) { $ready = $true; break }
        Start-Sleep -Seconds 1
    }
    if (-not $ready) { throw 'PostgreSQL test container did not become ready.' }
    $binding = (& docker port $containerName '5432/tcp').Trim()
    if ($binding -notmatch '^127\.0\.0\.1:(\d+)$') { throw 'Unexpected test port mapping.' }
    $env:CLEARIFY_DATABASE_TEST_URL = 'jdbc:postgresql://localhost:' + $Matches[1] + '/clearify_test'
    $env:CLEARIFY_DATABASE_TEST_USER = 'clearify_test'
    $env:CLEARIFY_DATABASE_TEST_PASSWORD = $env:POSTGRES_PASSWORD
    Push-Location -LiteralPath $projectDirectory
    try {
        & .\mvnw.cmd --batch-mode --no-transfer-progress verify
        if ($LASTEXITCODE -ne 0) { throw 'Backend verification failed.' }
    } finally { Pop-Location }
} finally {
    if ($started) { & docker stop $containerName | Out-Null }
    foreach ($settingName in $settingNames) { [Environment]::SetEnvironmentVariable($settingName,$previousSettings[$settingName],'Process') }
}
