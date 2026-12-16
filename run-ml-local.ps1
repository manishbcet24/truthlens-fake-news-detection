param()

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$envFile = Join-Path $projectRoot '.env'
$mlRoot = Join-Path $projectRoot 'ml-service'

if (-not (Test-Path -LiteralPath $envFile)) {
    throw 'Missing .env at the project root. Configure the shared ML_SERVICE_TOKEN first.'
}

foreach ($line in Get-Content -LiteralPath $envFile) {
    if ($line.Trim() -match '^ML_SERVICE_TOKEN=(.+)$') {
        $env:ML_SERVICE_TOKEN = $Matches[1].Trim().Trim('"').Trim("'")
        break
    }
}
if (-not $env:ML_SERVICE_TOKEN -or $env:ML_SERVICE_TOKEN -like 'replace-with-*') {
    throw 'Set ML_SERVICE_TOKEN in the root .env file before starting the ML service.'
}

$env:FLASK_HOST = '127.0.0.1'
$env:FLASK_PORT = '8000'
$env:CLASSIFIER_ARTIFACT_PATH = 'artifacts/classifier.joblib'
$env:VECTORIZER_ARTIFACT_PATH = 'artifacts/vectorizer.joblib'
$env:MODEL_METADATA_PATH = 'artifacts/metadata.json'

Push-Location $mlRoot
try {
    $venvPython = Join-Path $mlRoot '.venv\Scripts\python.exe'
    if (Test-Path -LiteralPath $venvPython) {
        & $venvPython -m app
    }
    else {
        python -m app
    }
}
finally {
    Pop-Location
}
