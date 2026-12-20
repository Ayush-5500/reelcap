# Builds the ReelCap APK without Android Studio or Gradle.
# Needs: JDK 17, Android SDK build-tools 36 and platform android-36 (compiles for Android 16 APIs, targets 34).
#
# ReelCap's unlock codes only work if the SAME secret is in both the phone app and your own copy of the
# "ReelCap Unlock" laptop tool. Make your own before relying on this for real:
#   1. Generate a fresh 64-character hex secret (one line, lowercase hex), e.g. in PowerShell:
#        -join ((1..64) | ForEach-Object { "{0:x}" -f (Get-Random -Max 16) }) | Set-Content my-secret.txt
#   2. Build with -SecretFile pointing at it, and keep that file private (never commit it).
#   3. Use the same file with the "ReelCap Unlock" tool (see its own folder) to generate codes for yourself.
#
# Usage (PowerShell, from this folder):
#   .\build.ps1 -KeyStore "C:\path\to\your.jks" -KsPass "<password>" -SecretFile "C:\path\to\your-secret.txt"
# Always sign updates with the same keystore, or your phone will refuse the update.
param(
  [Parameter(Mandatory=$true)][string]$KeyStore,
  [Parameter(Mandatory=$true)][string]$KsPass,
  [Parameter(Mandatory=$true)][string]$SecretFile,
  [string]$KsAlias = "reelcap",
  [int]$VersionCode = 1,
  [string]$VersionName = "1.0",
  [string]$Sdk = "$env:USERPROFILE\Android\Sdk",
  [string]$Jdk = "C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot\bin"
)
$ErrorActionPreference = "Continue"
$root = $PSScriptRoot
Set-Location $root
$bt = "$Sdk\build-tools\36.0.0"
$jar = "$Sdk\platforms\android-36\android.jar"
$b = Join-Path $root "build"
if (Test-Path $b) { Remove-Item -Recurse -Force $b -ErrorAction Stop }
New-Item -ItemType Directory -Force "$b\gen\app\reelcap","$b\classes","$b\dex" | Out-Null

$secret = (Get-Content $SecretFile -Raw).Trim()
if ($secret -notmatch '^[0-9a-f]{64}$') { throw "secret file must hold exactly 64 lowercase hex characters" }
[IO.File]::WriteAllText("$b\gen\app\reelcap\Secret.java", "package app.reelcap; final class Secret { static final String KEY = `"$secret`"; }")

& "$bt\aapt2.exe" compile --dir res -o "$b\res.zip"; if ($LASTEXITCODE) { throw "aapt2 compile" }
& "$bt\aapt2.exe" link -o "$b\base.apk" -I $jar --manifest AndroidManifest.xml --java "$b\gen" "$b\res.zip" `
  --min-sdk-version 29 --target-sdk-version 34 --version-code $VersionCode --version-name $VersionName
if ($LASTEXITCODE) { throw "aapt2 link" }

$srcs = Get-ChildItem -Recurse -Filter *.java src, "$b\gen" | ForEach-Object { $_.FullName }
& "$Jdk\javac.exe" -nowarn -Xlint:-options -source 8 -target 8 -encoding UTF-8 -bootclasspath $jar -classpath "$bt\core-lambda-stubs.jar" -d "$b\classes" $srcs
if ($LASTEXITCODE) { throw "javac" }
& "$Jdk\jar.exe" cf "$b\classes.jar" -C "$b\classes" .
if ($LASTEXITCODE) { throw "jar" }
& "$bt\d8.bat" --release --min-api 29 --lib $jar --output "$b\dex" "$b\classes.jar"
if ($LASTEXITCODE) { throw "d8" }

Add-Type -AssemblyName System.IO.Compression, System.IO.Compression.FileSystem
$z = [System.IO.Compression.ZipFile]::Open("$b\base.apk", "Update")
[System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($z, "$b\dex\classes.dex", "classes.dex", "Optimal") | Out-Null
$z.Dispose()

& "$bt\zipalign.exe" -f -p 4 "$b\base.apk" "$b\aligned.apk"; if ($LASTEXITCODE) { throw "zipalign" }
$out = Join-Path $root "ReelCap_v$VersionName.apk"
& "$Jdk\java.exe" -jar "$bt\lib\apksigner.jar" sign --ks $KeyStore --ks-key-alias $KsAlias `
  --ks-pass "pass:$KsPass" --key-pass "pass:$KsPass" --out $out "$b\aligned.apk"
if ($LASTEXITCODE) { throw "apksigner" }
& "$Jdk\java.exe" -jar "$bt\lib\apksigner.jar" verify $out
if ($LASTEXITCODE) { throw "verify" }
Remove-Item -Recurse -Force $b   # build folder holds a copy of the secret
Write-Host "Built $out"
