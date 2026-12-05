# Запуск PostgreSQL + Spring Boot backend через Docker Compose.
# Использование (из корня проекта):
#   powershell -ExecutionPolicy Bypass -File .\backend\start-compose.ps1
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    Write-Error 'Docker не найден. Установите и запустите Docker Desktop.'
}
if (-not (Test-Path (Join-Path $root '.env'))) {
    Write-Error 'Файл .env не найден в корне проекта. Скопируйте .env.example в .env и заполните значения.'
}

Write-Host 'Запуск PostgreSQL и backend (первая сборка может занять несколько минут)...' -ForegroundColor Cyan
docker compose --env-file .env -f backend/docker-compose.yml up -d --build --wait
if ($LASTEXITCODE -ne 0) {
    Write-Error 'Не удалось запустить контейнеры. Логи: docker compose --env-file .env -f backend/docker-compose.yml logs backend'
}

$port = 8080
$line = Select-String -Path (Join-Path $root '.env') -Pattern '^APP_PORT=(\d+)' | Select-Object -First 1
if ($line) { $port = $line.Matches[0].Groups[1].Value }

Write-Host ''
Write-Host 'Готово:' -ForegroundColor Green
Write-Host "  Web-интерфейс : http://localhost:$port/"
Write-Host "  Swagger UI    : http://localhost:$port/swagger-ui.html"
Write-Host "  REST API      : http://localhost:$port/api"
Write-Host "  OpenAPI JSON  : http://localhost:$port/v3/api-docs"
Write-Host "  Health        : http://localhost:$port/actuator/health"
Write-Host ''
Write-Host 'Остановка (данные базы сохраняются): docker compose --env-file .env -f backend/docker-compose.yml down'
