$ErrorActionPreference="Stop"
$out=$null
Push-Location $PSScriptRoot
try {
 $out=New-Item -ItemType Directory -Force -Path "out\tests-$([guid]::NewGuid().ToString('N'))"
 $files=(Get-ChildItem test\*.java).FullName
 $stubs=(Get-ChildItem test\platform -Filter *.java -Recurse).FullName
 javac -encoding UTF-8 -d $out.FullName src\ContinuityRule.java src\LegacyRule.java src\InsightRule.java src\UpdateRule.java src\UpdateSource.java src\BackgroundGuide.java src\SafetyRule.java src\LaunchRule.java src\Plan.java src\ProtectionRule.java src\RetryPlan.java src\WindowRule.java src\RunType.java src\UnlockRule.java src\ControlRule.java src\ObservationRule.java src\ProgressRule.java src\TimelineRule.java src\Diagnosis.java src\MockLocation.java $stubs src\MockRule.java src\MapGeo.java $files
 if($LASTEXITCODE){throw "Test compile failed"}
 foreach($file in $files){
  $name=[IO.Path]::GetFileNameWithoutExtension($file)
  java -ea -cp $out.FullName "com.autocheck.app.$name"
  if($LASTEXITCODE){throw "$name failed"}
  Write-Host "$name passed"
 }
}finally{
 Pop-Location
 if($out -and $out.Parent.FullName -eq (Join-Path $PSScriptRoot 'out') -and $out.Name -match '^tests-[a-f0-9]{32}$'){
  Remove-Item -LiteralPath $out.FullName -Force -Recurse
 }
}
