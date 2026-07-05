# deploy-lambda.ps1
# Empaqueta la funcion (mvn package) y la despliega en LocalStack (AWS Lambda emulado).
# Debe ejecutarse DESDE la carpeta emergency-alert-lambda, con LocalStack ya
# corriendo (ver docker-compose.yml, servicio "localstack").
#
# Uso:
#   .\scripts\deploy-lambda.ps1

$ErrorActionPreference = "Stop"

Write-Host "==> Compilando y empaquetando la funcion Lambda (mvn clean package)..." -ForegroundColor Cyan
mvn clean package -DskipTests

$jarPath = "target\emergency-alert-lambda.jar"
if (-Not (Test-Path $jarPath)) {
    Write-Host "ERROR: no se genero el jar esperado en $jarPath" -ForegroundColor Red
    exit 1
}

Write-Host "==> Verificando que LocalStack este disponible en http://localhost:4566 ..." -ForegroundColor Cyan
$healthCheck = curl.exe -s -o NUL -w "%{http_code}" http://localhost:4566/_localstack/health
if ($healthCheck -ne "200") {
    Write-Host "ERROR: LocalStack no responde en localhost:4566 (codigo HTTP: $healthCheck). Verifica que el contenedor 'mediconnect-localstack' este corriendo (docker ps)." -ForegroundColor Red
    exit 1
}
Write-Host "LocalStack responde correctamente (HTTP 200)." -ForegroundColor Green

$env:AWS_ACCESS_KEY_ID = "test"
$env:AWS_SECRET_ACCESS_KEY = "test"
$env:AWS_DEFAULT_REGION = "us-east-1"

Write-Host "==> Eliminando version previa de la funcion (si existe)..." -ForegroundColor Cyan
aws --endpoint-url=http://localhost:4566 lambda delete-function `
    --function-name emergency-alert-lambda 2>$null

Write-Host "==> Creando la funcion Lambda en LocalStack (runtime java17)..." -ForegroundColor Cyan
aws --endpoint-url=http://localhost:4566 lambda create-function `
    --function-name emergency-alert-lambda `
    --runtime java17 `
    --handler com.mediconnect.lambda.handler.EmergencyAlertHandler::handleRequest `
    --zip-file fileb://$jarPath `
    --role arn:aws:iam::000000000000:role/lambda-role `
    --timeout 30 `
    --memory-size 512

Write-Host "==> Funcion desplegada. Verificando..." -ForegroundColor Green
aws --endpoint-url=http://localhost:4566 lambda get-function --function-name emergency-alert-lambda

Write-Host ""
Write-Host "Listo. Prueba la funcion con:" -ForegroundColor Green
Write-Host "  .\scripts\invoke-lambda.ps1" -ForegroundColor Yellow
