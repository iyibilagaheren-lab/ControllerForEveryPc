$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

function Invoke-Maven {
    param([string[]]$Arguments)

    & mvn @Arguments
    if ($LASTEXITCODE -ne 0) {
        throw "Maven failed with exit code $LASTEXITCODE."
    }
}

Invoke-Maven @("clean", "package")
Invoke-Maven @(
    "dependency:copy-dependencies",
    "-DincludeScope=runtime",
    "-DoutputDirectory=target/app",
    "-DexcludeArtifactIds=javafx-base,javafx-controls,javafx-graphics"
)
Invoke-Maven @(
    "dependency:copy-dependencies",
    "-DincludeScope=runtime",
    "-DoutputDirectory=target/javafx-modules",
    "-DincludeArtifactIds=javafx-base,javafx-controls,javafx-graphics",
    "-DincludeClassifiers=win"
)

$applicationJar = Get-ChildItem "target\joy-controller-*.jar" -File |
    Select-Object -First 1
if ($null -eq $applicationJar) {
    throw "The application JAR was not produced."
}
Copy-Item $applicationJar.FullName "target\app"

$jpackage = $null
if ($env:JAVA_HOME) {
    $candidate = Join-Path $env:JAVA_HOME "bin\jpackage.exe"
    if (Test-Path $candidate) {
        $jpackage = $candidate
    }
}
if (-not $jpackage) {
    $javac = Get-Command javac -ErrorAction Stop
    $jpackage = Join-Path (Split-Path $javac.Source) "jpackage.exe"
}
if (-not (Test-Path $jpackage)) {
    throw "jpackage was not found. Install a full Java 25 JDK."
}

& $jpackage `
    --type app-image `
    --name JOYController `
    --input target/app `
    --main-jar $applicationJar.Name `
    --main-class com.controllerforeverypc.Launcher `
    --module-path target/javafx-modules `
    --add-modules javafx.controls,java.net.http `
    --java-options "--add-modules=javafx.controls,java.net.http" `
    --dest target
if ($LASTEXITCODE -ne 0) {
    throw "jpackage failed with exit code $LASTEXITCODE."
}

$launcher = Get-Item "target\JOYController\JOYController.exe"
$launcher.IsReadOnly = $false

Start-Sleep -Seconds 2
Compress-Archive `
    -Path "target\JOYController" `
    -DestinationPath "target\JOYController-windows.zip" `
    -Force
