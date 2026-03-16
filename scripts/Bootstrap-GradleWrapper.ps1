param(
    [string]$GradleVersion = '8.12.1'
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$WrapperDir = Join-Path $RepoRoot 'gradle\wrapper'
$JarPath = Join-Path $WrapperDir 'gradle-wrapper.jar'
$PropertiesPath = Join-Path $WrapperDir 'gradle-wrapper.properties'

if (-not (Test-Path $WrapperDir)) {
    New-Item -ItemType Directory -Force -Path $WrapperDir | Out-Null
}

$properties = @"
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-$GradleVersion-bin.zip
networkTimeout=10000
validateDistributionUrl=true
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
"@
$properties | Set-Content -Path $PropertiesPath -Encoding UTF8

if (Test-Path $JarPath) {
    Write-Host "gradle-wrapper.jar already exists: $JarPath"
    return
}

$urls = @(
    "https://raw.githubusercontent.com/gradle/gradle/v$GradleVersion/gradle/wrapper/gradle-wrapper.jar",
    "https://github.com/gradle/gradle/raw/v$GradleVersion/gradle/wrapper/gradle-wrapper.jar"
)

foreach ($url in $urls) {
    try {
        Invoke-WebRequest -Uri $url -OutFile $JarPath -UseBasicParsing
        if (Test-Path $JarPath) {
            Write-Host "Downloaded gradle-wrapper.jar from $url"
            return
        }
    } catch {
        Write-Warning "Failed to download from $url : $($_.Exception.Message)"
    }
}

throw "gradle-wrapper.jar download failed. 네트워크가 가능한 환경에서 다시 실행하거나 gradle-wrapper.jar 를 수동으로 gradle/wrapper/ 에 넣으세요."
