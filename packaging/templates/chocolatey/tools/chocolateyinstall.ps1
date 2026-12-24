$ErrorActionPreference = 'Stop'

# asyncapi.exe in the tools folder: Chocolatey puts a shim for it on PATH.
Install-ChocolateyZipPackage `
  -PackageName $env:ChocolateyPackageName `
  -Url64bit '{{url:windows-x64}}' `
  -Checksum64 '{{sha256:windows-x64}}' `
  -ChecksumType64 'sha256' `
  -UnzipLocation (Split-Path -Parent $MyInvocation.MyCommand.Definition)
