# invoke-lambda.ps1
# Invoca manualmente la funcion Lambda ya desplegada en LocalStack, usando
# el evento de ejemplo (scripts/sample-event.json). Util para una primera
# prueba de humo sin depender de Kafka.
#
# Uso:
#   .\scripts\invoke-lambda.ps1

$ErrorActionPreference = "Stop"

$env:AWS_ACCESS_KEY_ID = "test"
$env:AWS_SECRET_ACCESS_KEY = "test"
$env:AWS_DEFAULT_REGION = "us-east-1"

Write-Host "==> Invocando emergency-alert-lambda con scripts/sample-event.json ..." -ForegroundColor Cyan

aws --endpoint-url=http://localhost:4566 lambda invoke `
    --function-name emergency-alert-lambda `
    --payload fileb://scripts/sample-event.json `
    --cli-binary-format raw-in-base64-out `
    scripts/lambda-output.json

Write-Host ""
Write-Host "==> Respuesta de la Lambda:" -ForegroundColor Green
Get-Content scripts/lambda-output.json | Write-Host
