$ErrorActionPreference = "Stop"
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
& "C:\Program Files\nodejs\node.exe" (Join-Path $scriptDir "server.js")
