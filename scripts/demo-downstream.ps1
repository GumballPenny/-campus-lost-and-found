param([ValidateSet('ok','slow','reject','unavailable')][string]$Mode='ok')
$ErrorActionPreference='Stop'
$java21=$env:JAVA_HOME -and (Test-Path "$env:JAVA_HOME/release") -and
    ((Get-Content "$env:JAVA_HOME/release" -Raw) -match 'JAVA_VERSION="21[.\"]')
$jdk=if($java21){$env:JAVA_HOME}else{
    (Get-ChildItem 'C:/Program Files/Java' -Directory -Filter 'jdk-21*' -ErrorAction SilentlyContinue |
        Select-Object -First 1).FullName
}
if(-not $jdk){throw 'Install Java 21 or point JAVA_HOME to its installation folder.'}
& (Join-Path $jdk 'bin/java.exe') (Join-Path $PSScriptRoot 'FoundItemCheckDemo.java') $Mode
if($LASTEXITCODE -ne 0){exit $LASTEXITCODE}
