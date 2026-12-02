$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$target = Join-Path $PSScriptRoot 'gradle\wrapper\gradle-wrapper.jar'
Invoke-WebRequest 'https://raw.githubusercontent.com/gradle/gradle/v8.9.0/gradle/wrapper/gradle-wrapper.jar' -OutFile $target
Write-Host 'Wrapper siap. Buka folder SiagaNusantara di Android Studio.'
