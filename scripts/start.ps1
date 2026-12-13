# Run from the project root. On a fresh clone prepare MySQL as described in README.md first.
$ErrorActionPreference='Stop'
. ./scripts/environment.ps1
if ((Test-Path .local/mysql) -and (Test-Path .local/db.ps1) -and $env:DB_PORT -eq '33317') {
    $client = [Net.Sockets.TcpClient]::new()
    try { $client.Connect('127.0.0.1',33317) }
    catch { & ./.local/db.ps1 }
    finally { $client.Dispose() }
}
try { $health = (Invoke-RestMethod http://127.0.0.1:8080/actuator/health -TimeoutSec 5).status } catch { $health = $null }
if ($health -eq 'UP') {
    Write-Output 'An application is already healthy on http://localhost:8080. Check the storefront before starting another copy.'
    return
}
mvn.cmd -f backend/pom.xml package -DskipTests
if ($LASTEXITCODE) { throw 'Build failed.' }
java.exe -jar backend/target/shopsphere-1.0.0.jar
if ($LASTEXITCODE) { throw 'Startup failed. Check database access and port 8080.' }
