# Push notification script for video recording
# Usage: .\send-notification-for-video.ps1

param(
    [Parameter(Mandatory=$false)]
    [string]$FcmToken,
    
    [string]$BaseUrl = "http://localhost:8080"
)

# Set UTF-8 encoding for Korean characters
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$OutputEncoding = [System.Text.Encoding]::UTF8
chcp 65001 | Out-Null

# Initialize FcmToken if not provided
if ($null -eq $FcmToken) {
    $FcmToken = ""
}

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Push Notification for Video Recording" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

if ([string]::IsNullOrWhiteSpace($FcmToken)) {
    Write-Host "Please enter FCM Token:" -ForegroundColor Yellow
    Write-Host "(Check Android Studio Logcat with 'FcmTokenService' filter)" -ForegroundColor Gray
    Write-Host ""
    $FcmToken = Read-Host "FCM Token"
}

if ([string]::IsNullOrWhiteSpace($FcmToken)) {
    Write-Host "FCM Token is required." -ForegroundColor Red
    exit 1
}

Write-Host ""
Write-Host "Select notification type:" -ForegroundColor Yellow
Write-Host "  1) Youth Policy Notification" -ForegroundColor White
Write-Host "  2) Housing Notification" -ForegroundColor White
Write-Host "  3) Custom" -ForegroundColor White
Write-Host ""
$choice = Read-Host "Select (1-3)"

$title = ""
$body = ""

switch ($choice) {
    "1" {
        $title = "청년정책 알림"
        $body = "새로운 청년정책이 등록되었습니다! 확인해보세요."
    }
    "2" {
        $title = "임대주택 알림"
        $body = "임대주택 모집 공고가 시작되었습니다. 신청 기간을 확인하세요."
    }
    "3" {
        $title = Read-Host "Notification Title"
        $body = Read-Host "Notification Body"
    }
    default {
        $title = "테스트 알림"
        $body = "푸시알림 테스트입니다."
    }
}

Write-Host ""
$tokenPreview = if ($FcmToken.Length -gt 30) { $FcmToken.Substring(0, 30) + "..." } else { $FcmToken }
Write-Host "FCM Token: $tokenPreview" -ForegroundColor Gray
Write-Host "Title: $title" -ForegroundColor Gray
Write-Host "Body: $body" -ForegroundColor Gray
Write-Host "Server: $BaseUrl" -ForegroundColor Gray
Write-Host ""

$requestBody = @{
    fcmToken = $FcmToken
    title = $title
    body = $body
} | ConvertTo-Json -Depth 10 -Compress

# Ensure UTF-8 encoding for JSON body
$utf8Bytes = [System.Text.Encoding]::UTF8.GetBytes($requestBody)
$requestBody = [System.Text.Encoding]::UTF8.GetString($utf8Bytes)

$uri = "$BaseUrl/auth/test-notification-by-token"

Write-Host "Press Enter after preparing for video recording..." -ForegroundColor Yellow
Write-Host "(Put app in background and start screen recording)" -ForegroundColor Gray
Write-Host ""
Read-Host "Press Enter when ready"

Write-Host ""
Write-Host "Sending notification..." -ForegroundColor Yellow
Write-Host ""

try {
    $headers = @{
        "Content-Type" = "application/json; charset=utf-8"
    }
    $response = Invoke-RestMethod -Uri $uri -Method POST -Headers $headers -Body $requestBody -ErrorAction Stop
    
    Write-Host "Notification sent successfully!" -ForegroundColor Green
    Write-Host ""
    Write-Host "Now record the following:" -ForegroundColor Cyan
    Write-Host "  1. Top notification display" -ForegroundColor White
    Write-Host "  2. Click notification to open app" -ForegroundColor White
    Write-Host "  3. Check notification in inbox" -ForegroundColor White
    Write-Host ""
    
} catch {
    Write-Host "Failed to send notification!" -ForegroundColor Red
    Write-Host ""
    
    if ($_.Exception.Response) {
        $statusCode = $_.Exception.Response.StatusCode.value__
        Write-Host "HTTP Status Code: $statusCode" -ForegroundColor Red
        
        try {
            $reader = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
            $responseBody = $reader.ReadToEnd()
            Write-Host "Response Body: $responseBody" -ForegroundColor Yellow
        } catch {
            Write-Host "Could not read response body." -ForegroundColor Yellow
        }
    } else {
        Write-Host "Error Message: $($_.Exception.Message)" -ForegroundColor Red
    }
    
    Write-Host ""
    Write-Host "Check the following:" -ForegroundColor Yellow
    Write-Host "  1. Is backend server running? ($BaseUrl)" -ForegroundColor Gray
    Write-Host "  2. Is FCM token correct?" -ForegroundColor Gray
    Write-Host "  3. Is Firebase Admin SDK initialized?" -ForegroundColor Gray
    
    exit 1
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
