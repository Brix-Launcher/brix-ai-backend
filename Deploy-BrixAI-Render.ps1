$ErrorActionPreference = "Stop"
Write-Host "`n===== RENDER PRODUCTION SETUP =====" -ForegroundColor Cyan
$renderApiKeySecure = Read-Host "Render API Key paste karo" -AsSecureString
$serviceId = Read-Host "Render Service ID paste karo (srv-...)"
if ($serviceId -notmatch "^srv-") {
    throw "Service ID invalid hai. Iska format srv-... hona chahiye."
}
$renderApiKey = [System.Net.NetworkCredential]::new(
    "",
    $renderApiKeySecure
).Password
$headers = @{
    Authorization = "Bearer $renderApiKey"
    Accept        = "application/json"
    "Content-Type" = "application/json"
}
Write-Host "`nRender service verify ho rahi hai..." -ForegroundColor Yellow
$service = Invoke-RestMethod `
    -Method Get `
    -Uri "https://api.render.com/v1/services/$serviceId" `
    -Headers $headers `
    -TimeoutSec 30
Write-Host "Service found: $($service.name)" -ForegroundColor Green
# Local .env securely read karo
$envFile = ".\.env"
if (-not (Test-Path $envFile)) {
    throw ".env file nahi mili: $envFile"
}
$allowedKeys = @(
    "GROQ_API_KEY",
    "GROQ_BASE_URL",
    "GROQ_TEXT_MODEL",
    "GROQ_VISION_MODEL",
    "GROQ_SPEECH_MODEL",
    "CLOUDFLARE_ACCOUNT_ID",
    "CLOUDFLARE_API_TOKEN",
    "IMAGE_MODEL"
)
$envMap = @{}
foreach ($line in Get-Content $envFile) {
    $trimmed = $line.Trim()
    if (
        $trimmed.Length -eq 0 -or
        $trimmed.StartsWith("#") -or
        -not $trimmed.Contains("=")
    ) {
        continue
    }
    $parts = $trimmed.Split("=", 2)
    $key = $parts[0].Trim()
    $value = $parts[1].Trim().Trim('"').Trim("'")
    if ($allowedKeys -contains $key -and $value.Length -gt 0) {
        $envMap[$key] = $value
    }
}
$missing = $allowedKeys |
    Where-Object { -not $envMap.ContainsKey($_) }
if ($missing.Count -gt 0) {
    Write-Host "`nMissing environment variables:" -ForegroundColor Red
    $missing | ForEach-Object { Write-Host " - $_" }
    throw ".env mein required values missing hain."
}
Write-Host "`nEnvironment variables upload ho rahi hain..." -ForegroundColor Yellow
foreach ($key in $allowedKeys) {
    $body = @{
        value = $envMap[$key]
    } | ConvertTo-Json
    Invoke-RestMethod `
        -Method Put `
        -Uri "https://api.render.com/v1/services/$serviceId/env-vars/$key" `
        -Headers $headers `
        -Body $body `
        -TimeoutSec 30 | Out-Null
    Write-Host "Set: $key" -ForegroundColor Green
}
Write-Host "`nService configuration update ho rahi hai..." -ForegroundColor Yellow
$serviceBody = @{
    branch       = "main"
    buildCommand = "npm install"
    startCommand = "npm start"
    autoDeploy   = "yes"
} | ConvertTo-Json
try {
    Invoke-RestMethod `
        -Method Patch `
        -Uri "https://api.render.com/v1/services/$serviceId" `
        -Headers $headers `
        -Body $serviceBody `
        -TimeoutSec 30 | Out-Null
}
catch {
    Write-Host "Service config API ne kuch fields reject ki. Deploy continue karenge." -ForegroundColor Yellow
}
Write-Host "`nLatest deploy trigger ho raha hai..." -ForegroundColor Yellow
$deployBody = @{
    clearCache = "clear"
} | ConvertTo-Json
$deploy = Invoke-RestMethod `
    -Method Post `
    -Uri "https://api.render.com/v1/services/$serviceId/deploys" `
    -Headers $headers `
    -Body $deployBody `
    -TimeoutSec 30
Write-Host "Deploy triggered successfully." -ForegroundColor Green
Write-Host "`nWaiting for online backend..." -ForegroundColor Yellow
$healthUrl = "https://brix-ai-backend.onrender.com/api/health"
$ready = $false
for ($i = 1; $i -le 60; $i++) {
    Start-Sleep -Seconds 10
    try {
        $health = Invoke-RestMethod `
            -Uri $healthUrl `
            -TimeoutSec 20
        if ($health.status -eq "ok") {
            $ready = $true
            break
        }
    }
    catch {
        Write-Host "Waiting deploy... attempt $i/60"
    }
}
if (-not $ready) {
    throw "Deploy trigger ho gaya, lekin health endpoint abhi ready nahi hua."
}
Write-Host "`nRENDER BACKEND ONLINE" -ForegroundColor Green
$health | Format-List
