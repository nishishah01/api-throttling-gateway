$ErrorActionPreference = "SilentlyContinue"

Write-Host "=== Rate Limiter Quick Test ==="
Write-Host ""

Write-Host "4. Making 12 requests (capacity is 10)..."
$success_count = 0
$blocked_count = 0

for ($i = 1; $i -le 12; $i++) {
    try {
        $response = Invoke-WebRequest -Uri "http://localhost:8080/api/test" -Method Get -ErrorAction Stop
        if ($response.StatusCode -eq 200) {
            Write-Host "  Request $i: ✓ Allowed (200)" -ForegroundColor Green
            $success_count++
        }
    } catch {
        if ($_.Exception.Response.StatusCode.value__ -eq 429) {
            Write-Host "  Request $i: ✗ Blocked (429)" -ForegroundColor Red
            $blocked_count++
        } else {
            $status = $_.Exception.Response.StatusCode.value__
            if ($null -eq $status) {
                Write-Host "  Request $i: ✗ Failed to connect" -ForegroundColor Yellow
            } else {
                Write-Host "  Request $i: ? Status ($status)" -ForegroundColor Yellow
            }
        }
    }
}
Write-Host ""

Write-Host "5. Final Rate Limit Status:"
try {
    $final_status = Invoke-RestMethod -Uri "http://localhost:8080/gateway/rate-limit/status" -Method Get -ErrorAction Stop
    $final_status | ConvertTo-Json | Write-Host
    $final_tokens = $final_status.availableTokens
} catch {
    Write-Host "Could not fetch final status"
    $final_tokens = "unknown"
}
Write-Host ""

Write-Host "=== Test Summary ==="
Write-Host "Successful requests: $success_count"
Write-Host "Blocked requests: $blocked_count"
Write-Host "Final tokens: $final_tokens"
Write-Host ""

if ($success_count -eq 10 -and $blocked_count -eq 2) {
    Write-Host "✓ Test PASSED! Rate limiting is working correctly." -ForegroundColor Green
} else {
    Write-Host "⚠ Test results unexpected. Check configuration." -ForegroundColor Yellow
}
