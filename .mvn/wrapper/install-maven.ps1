# Utilisé par mvnw.cmd : télécharge (une seule fois) la distribution Maven déclarée dans
# maven-wrapper.properties, vérifie son SHA-512 et affiche le chemin de MAVEN_HOME.
$ErrorActionPreference = 'Stop'

$props = @{}
Get-Content (Join-Path $PSScriptRoot 'maven-wrapper.properties') |
  Where-Object { $_ -match '^\s*([^#=]+)=(.*)$' } |
  ForEach-Object { $props[$Matches[1].Trim()] = $Matches[2].Trim() }

$url = $props['distributionUrl']
$zipName = Split-Path $url -Leaf
$distName = $zipName -replace '-bin\.zip$', ''
$userHome = if ($env:MAVEN_USER_HOME) { $env:MAVEN_USER_HOME } else { Join-Path $HOME '.m2' }
$distsDir = Join-Path $userHome 'wrapper\dists'
$mavenHome = Join-Path $distsDir $distName

if (-not (Test-Path (Join-Path $mavenHome 'bin\mvn.cmd'))) {
  New-Item -ItemType Directory -Force $distsDir | Out-Null
  $tmp = Join-Path ([IO.Path]::GetTempPath()) ([Guid]::NewGuid())
  New-Item -ItemType Directory $tmp | Out-Null
  try {
    $zip = Join-Path $tmp $zipName
    [Console]::Error.WriteLine("Downloading $url")
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    (New-Object Net.WebClient).DownloadFile($url, $zip)
    $expected = $props['distributionSha512Sum']
    if ($expected -and (Get-FileHash $zip -Algorithm SHA512).Hash -ne $expected) {
      throw "Checksum mismatch for $zipName"
    }
    Expand-Archive $zip -DestinationPath $tmp
    if (Test-Path $mavenHome) { Remove-Item -Recurse -Force $mavenHome }
    Move-Item (Join-Path $tmp $distName) $mavenHome
  } finally {
    Remove-Item -Recurse -Force $tmp -ErrorAction SilentlyContinue
  }
}

Write-Output $mavenHome
