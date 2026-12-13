# Dot-source from the repository root. Values use the simple KEY=value format.
$ErrorActionPreference = 'Stop'
if (!(Test-Path .env)) {
    function New-ShopValue { 'Ss8!' + [guid]::NewGuid().ToString('N') }
    @(
        "DB_PASSWORD=$(New-ShopValue)"
        "MYSQL_ROOT_PASSWORD=$(New-ShopValue)"
        "JWT_SECRET=$(New-ShopValue)$(New-ShopValue)"
        "DEMO_PASSWORD=$(New-ShopValue)"
        "ADMIN_PASSWORD=$(New-ShopValue)"
    ) | Set-Content .env -Encoding ascii
}
foreach ($line in Get-Content .env) {
    if ($line -match '^([A-Z_0-9]+)=(.*)$') {
        [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2], 'Process')
    }
}
if (Test-Path .local/jdk21.0.13_1/bin/java.exe) {
    $env:JAVA_HOME = "$PWD\.local\jdk21.0.13_1"
    $env:Path = "$env:JAVA_HOME\bin;$PWD\.local\apache-maven-3.9.11\bin;$env:Path"
}
