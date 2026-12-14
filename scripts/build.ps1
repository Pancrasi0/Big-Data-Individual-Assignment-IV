# Windows version of build.sh: downloads Hazelcast (once, into lib\) and compiles the sources into out\.
#   powershell -ExecutionPolicy Bypass -File scripts\build.ps1
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')

$HazelcastVersion = '5.7.0'
$HazelcastJar = Join-Path 'lib' "hazelcast-$HazelcastVersion.jar"
$HazelcastUrl = "https://repo1.maven.org/maven2/com/hazelcast/hazelcast/$HazelcastVersion/hazelcast-$HazelcastVersion.jar"

if (-not (Test-Path $HazelcastJar)) {
    New-Item -ItemType Directory -Force -Path 'lib' | Out-Null
    Write-Host "Downloading Hazelcast $HazelcastVersion from Maven Central..."
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    Invoke-WebRequest -Uri $HazelcastUrl -OutFile "$HazelcastJar.part" -UseBasicParsing
    Move-Item -Path "$HazelcastJar.part" -Destination $HazelcastJar
}

if (Test-Path 'out') { Remove-Item -Recurse -Force 'out' }
New-Item -ItemType Directory -Path 'out' | Out-Null
$Sources = Get-ChildItem -Recurse -Path 'src' -Filter '*.java' | ForEach-Object { $_.FullName }
& javac --release 21 -encoding UTF-8 -cp $HazelcastJar -d 'out' $Sources
if ($LASTEXITCODE -ne 0) { throw 'javac failed' }
Write-Host 'Built into .\out (classpath: out;lib\*)'
