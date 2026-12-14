# Run from PowerShell to start StudyMate with local document Quiz generation.
$ErrorActionPreference = 'Stop'
Push-Location (Join-Path $PSScriptRoot '..')
try {
    if (!(Test-Path .env)) { Copy-Item .env.example .env }
    docker compose --profile ai up -d --wait postgres ollama
    if ($LASTEXITCODE) { throw 'Docker Compose could not start the demo services.' }
    docker compose exec -T ollama ollama pull qwen2.5:7b
    if ($LASTEXITCODE) { throw 'Could not load the Quiz model.' }
    $env:STUDYMATE_AI_ENABLED = 'true'
    $env:STUDYMATE_AI_BASE_URL = 'http://127.0.0.1:11434/v1'
    $env:STUDYMATE_AI_MODEL = 'qwen2.5:7b'
    $env:STUDYMATE_AI_API_KEY = 'ollama-local'
    foreach ($line in Get-Content .env) {
        if ($line -match '^(SPRING_DATASOURCE_(?:URL|USERNAME|PASSWORD))=(.*)$') {
            [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2], 'Process')
        }
    }
    & .\mvnw.cmd spring-boot:run
    if ($LASTEXITCODE) { throw 'StudyMate backend stopped with an error.' }
} finally { Pop-Location }
