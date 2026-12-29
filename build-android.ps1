# Requires a JDK (tested with 21), Android SDK platform 34 and Build Tools 35.0.0.
param(
    [string] $SdkRoot,
    [string] $BuildToolsVersion = '35.0.0',
    [string] $SigningDir
)

$ErrorActionPreference = 'Stop'
function Invoke-AndroidTool {
    param([string] $ExecutablePath)
    & $ExecutablePath @args
    if ($LASTEXITCODE -ne 0) { throw "$ExecutablePath exited with code $LASTEXITCODE" }
}

if (!$SdkRoot) {
    $SdkRoot = @(
        "$PSScriptRoot\build\sdk"
        $env:ANDROID_SDK_ROOT
        $env:ANDROID_HOME
        "$env:LOCALAPPDATA\Android\Sdk"
    ) | Where-Object {
        $_ -and (Test-Path -LiteralPath "$_\platforms\android-34\android.jar") -and
        (Test-Path -LiteralPath "$_\build-tools\$BuildToolsVersion\aapt2.exe")
    } | Select-Object -First 1
}
if (!$SdkRoot) { throw 'Android SDK not found. Specify -SdkRoot with platform 34 and Build Tools installed.' }
$tools = "$SdkRoot\build-tools\$BuildToolsVersion"
$platform = "$SdkRoot\platforms\android-34\android.jar"
$signer = "$tools\lib\apksigner.jar"
$app = "$PSScriptRoot\android"
$dist = "$PSScriptRoot\dist"
# A fresh class directory prevents removed Java classes from entering a later APK.
$work = "$PSScriptRoot\build\android\$([guid]::NewGuid().ToString('N'))"
New-Item -ItemType Directory -Force -Path "$work\classes", "$work\dex", $dist | Out-Null

Invoke-AndroidTool "$tools\aapt2.exe" compile --dir "$app\res" -o "$work\resources.zip"
Invoke-AndroidTool "$tools\aapt2.exe" link -I $platform --manifest "$app\AndroidManifest.xml" `
    -o "$work\app.apk" "$work\resources.zip"

$sources = (Get-ChildItem -LiteralPath "$PSScriptRoot\shared\src", "$app\src" -Recurse -File -Filter '*.java').FullName
Invoke-AndroidTool javac -encoding UTF-8 -source 8 -target 8 '-Xlint:-options' `
    -bootclasspath "$platform;$tools\core-lambda-stubs.jar" -d "$work\classes" @sources
Invoke-AndroidTool jar cf "$work\classes.jar" -C "$work\classes" .
Invoke-AndroidTool java -cp "$tools\lib\d8.jar" com.android.tools.r8.D8 --release --min-api 23 `
    --lib $platform --output "$work\dex" "$work\classes.jar"
Invoke-AndroidTool jar uf "$work\app.apk" -C "$work\dex" .
Invoke-AndroidTool "$tools\zipalign.exe" 4 "$work\app.apk" "$work\aligned.apk"

# Keep both files private and back them up together for future app updates.
$private = if ($SigningDir) { (Resolve-Path -LiteralPath $SigningDir).ProviderPath } else { "$PSScriptRoot\.android-signing" }
$store = "$private\FormulaDoku.p12"
$passwordFile = "$private\password.txt"
if ($SigningDir -and (!(Test-Path -LiteralPath $store) -or !(Test-Path -LiteralPath $passwordFile))) {
    throw 'SigningDir must contain the existing FormulaDoku.p12 and password.txt.'
}
if (!(Test-Path -LiteralPath $store)) {
    New-Item -ItemType Directory -Path $private -Force | Out-Null
    if (!(Test-Path -LiteralPath $passwordFile)) {
        $bytes = New-Object byte[] 32
        $random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
        try { $random.GetBytes($bytes) } finally { $random.Dispose() }
        [IO.File]::WriteAllText($passwordFile, [Convert]::ToBase64String($bytes), [Text.Encoding]::ASCII)
    }
    Invoke-AndroidTool keytool -genkeypair -storetype PKCS12 -keystore $store '-storepass:file' $passwordFile `
        -alias formuladoku -keyalg RSA -keysize 3072 -validity 12000 -dname 'CN=FormulaDoku'
}
Invoke-AndroidTool java -jar $signer sign --ks $store --ks-key-alias formuladoku `
    --ks-pass "file:$passwordFile" --v4-signing-enabled false --out "$work\signed.apk" "$work\aligned.apk"
Invoke-AndroidTool "$tools\zipalign.exe" -c 4 "$work\signed.apk"
Invoke-AndroidTool java -jar $signer verify --verbose "$work\signed.apk"
Copy-Item -LiteralPath "$work\signed.apk" -Destination "$dist\FormulaDoku.apk" -Force
Write-Host "Built $dist\FormulaDoku.apk"
