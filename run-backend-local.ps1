param()

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$envFile = Join-Path $projectRoot '.env'

if (-not (Test-Path -LiteralPath $envFile)) {
    throw "Missing .env. Copy .env.example to .env, then set the MySQL app username and password locally."
}

foreach ($line in Get-Content -LiteralPath $envFile) {
    $trimmed = $line.Trim()
    if (-not $trimmed -or $trimmed.StartsWith('#') -or $trimmed -notmatch '^([A-Za-z_][A-Za-z0-9_]*)=(.*)$') {
        continue
    }
    $name = $Matches[1]
    $value = $Matches[2].Trim()
    if ($value.Length -ge 2 -and (($value.StartsWith('"') -and $value.EndsWith('"')) -or ($value.StartsWith("'") -and $value.EndsWith("'")))) {
        $value = $value.Substring(1, $value.Length - 2)
    }
    [Environment]::SetEnvironmentVariable($name, $value, 'Process')
}

if (-not $env:SPRING_DATASOURCE_USERNAME -or -not $env:SPRING_DATASOURCE_PASSWORD -or $env:SPRING_DATASOURCE_PASSWORD -like 'replace-with-*') {
    throw 'Set SPRING_DATASOURCE_USERNAME and SPRING_DATASOURCE_PASSWORD in the ignored .env file first.'
}

# Local MySQL runs on the host. The .env.example URL is for Docker Compose.
$env:SPRING_DATASOURCE_URL = 'jdbc:mysql://127.0.0.1:3306/truthlens?useUnicode=true&characterEncoding=utf8&serverTimezone=UTC'

Push-Location $projectRoot
try {
    mvn -f backend/pom.xml spring-boot:run
    if ($LASTEXITCODE -ne 0) {
        throw "Spring Boot exited with code $LASTEXITCODE. Check the database connection and migration error above."
    }
}
finally {
    Pop-Location
}
