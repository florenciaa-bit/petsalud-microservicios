# Inicia los 4 servicios de PetSalud, cada uno en su propia ventana.
# Uso (desde la carpeta del proyecto):
#   powershell -ExecutionPolicy Bypass -File .\iniciar.ps1

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

if (-not (Test-Path ".env")) {
    Write-Host "Falta el archivo .env en esta carpeta. Copia .env.example como .env y completalo." -ForegroundColor Red
    exit 1
}

Write-Host "Compilando e instalando la libreria comun..." -ForegroundColor Cyan
.\mvnw.cmd -q install -DskipTests
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

# Primero usuarios: los otros servicios lo consultan
$servicios = @("ms-usuarios", "ms-clinica", "ms-comercio", "api-gateway")
foreach ($s in $servicios) {
    Write-Host "Iniciando $s..." -ForegroundColor Green
    Start-Process powershell -ArgumentList "-NoExit", "-Command",
        "`$Host.UI.RawUI.WindowTitle = '$s'; Set-Location '$PSScriptRoot'; .\mvnw.cmd -pl $s spring-boot:run"
    Start-Sleep -Seconds 10
}

Write-Host ""
Write-Host "Cuando las 4 ventanas digan 'Started ...Application', abre:" -ForegroundColor Cyan
Write-Host "  Swagger UI unificado: http://localhost:8080/swagger-ui.html"
Write-Host "Para detener: cierra las 4 ventanas o presiona Ctrl+C en cada una."
