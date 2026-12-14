# Windows version of start_worker.sh: starts one worker on THIS machine for experiment M.
#   powershell -ExecutionPolicy Bypass -File scripts\start_worker.ps1 -Members 192.168.1.17,192.168.1.27,192.168.1.30 -Bind 192.168.1.30
# -Members  the IP of every machine that runs a worker (the same list on every machine)
# -Bind     the IP of THIS machine on the network shared with the others
# -Heap     maximum heap of the worker (default 2g)
# The first time, Windows Firewall asks whether Java may accept connections: allow it on PRIVATE networks.
param(
    [Parameter(Mandatory = $true)][string]$Members,
    [Parameter(Mandatory = $true)][string]$Bind,
    [string]$ClusterName = 'matmul-a4',
    [string]$Heap = '2g'
)
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')

if (-not (Test-Path 'out')) {
    throw 'Build first: powershell -ExecutionPolicy Bypass -File scripts\build.ps1'
}

$Classpath = 'out' + [IO.Path]::PathSeparator + (Join-Path 'lib' '*')
$JvmFlags = @(
    "-Xmx$Heap", '-XX:+UseParallelGC',
    '--add-modules', 'java.se',
    '--add-exports', 'java.base/jdk.internal.ref=ALL-UNNAMED',
    '--add-opens', 'java.base/java.lang=ALL-UNNAMED',
    '--add-opens', 'java.base/sun.nio.ch=ALL-UNNAMED',
    '--add-opens', 'java.management/sun.management=ALL-UNNAMED',
    '--add-opens', 'jdk.management/com.sun.management.internal=ALL-UNNAMED'
)
& java @JvmFlags -cp $Classpath bigdata.matmul.Main worker --members $Members --bind $Bind --cluster-name $ClusterName
