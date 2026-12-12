$ErrorActionPreference='Stop'
[Net.ServicePointManager]::DefaultConnectionLimit=8
[Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12
$stageRoot=$PSScriptRoot
$donor=Join-Path $stageRoot 'donor'
$tasks=New-Object 'System.Collections.Generic.Queue[object]'
$allowed=@(130,131,132,133,137,138,140,141,142,143,144,145,146,147,148,149,170)
$planned=@()
foreach($category in @('Character/Cap','Character/Weapon','Item/Pet')){
 $index=Get-Content (Join-Path $donor ($category.Replace('/','-')+'-index.json')) -Raw|ConvertFrom-Json
 foreach($name in $index.children){
  if($name -notmatch '^\d+\.img$'){continue}
  $id=[int]$name.Split('.')[0]
  if($category -eq 'Character/Weapon' -and [int][Math]::Floor($id/10000) -notin $allowed){continue}
  $serverCategory=$category.Replace('Character/','Character.wz/').Replace('Item/','Item.wz/')
  $existing=Join-Path 'C:\C_Dev_maple_NEW\Cosmic\wz' ($serverCategory+'\'+$name+'.xml')
  $row=[pscustomobject]@{path=($category+'/'+$name);id=$id;existing=(Test-Path -LiteralPath $existing)}
  $planned+=$row
  if(!$row.existing){$tasks.Enqueue($row)}
 }
}
foreach($name in @('Eqp.img','Pet.img')){$tasks.Enqueue([pscustomobject]@{path=('String/'+$name);id=0;existing=$false})}
[IO.File]::WriteAllText((Join-Path $stageRoot 'asset-plan.json'),($planned|ConvertTo-Json -Depth 5))
$total=$tasks.Count;$complete=0;$failed=0
$pool=[RunspaceFactory]::CreateRunspacePool(1,3);$pool.Open()
$workers=New-Object 'System.Collections.Generic.List[object]'
$worker={param($base,$relative)
 $ErrorActionPreference='Stop'
 $file=Join-Path $base $relative
 New-Item -ItemType Directory (Split-Path $file) -Force|Out-Null
 if(Test-Path -LiteralPath $file){return [pscustomobject]@{path=$relative;status='cached';bytes=(Get-Item $file).Length}}
 $last=''
 for($attempt=1;$attempt -le 3;$attempt++){
  try{Invoke-WebRequest ('https://maplestory.io/api/wz/export/GMS/200/'+$relative+'?rawImage=true') -UseBasicParsing -TimeoutSec 90 -OutFile ($file+'.part');Move-Item -LiteralPath ($file+'.part') -Destination $file;return [pscustomobject]@{path=$relative;status='downloaded';bytes=(Get-Item $file).Length}}
  catch{$last=$_.Exception.Message;Start-Sleep -Milliseconds (500*$attempt)}
 }
 return [pscustomobject]@{path=$relative;status='failed';error=$last}
}
try{
 while($tasks.Count -gt 0 -or $workers.Count -gt 0){
  while($tasks.Count -gt 0 -and $workers.Count -lt 3){$row=$tasks.Dequeue();$ps=[PowerShell]::Create();$ps.RunspacePool=$pool;[void]$ps.AddScript($worker).AddArgument($donor).AddArgument($row.path);$workers.Add([pscustomobject]@{shell=$ps;handle=$ps.BeginInvoke();path=$row.path})}
  foreach($job in @($workers.ToArray())){if($job.handle.IsCompleted){$result=$job.shell.EndInvoke($job.handle);$job.shell.Dispose();[void]$workers.Remove($job);foreach($row in $result){$complete++;if($row.status -eq 'failed'){$failed++};Add-Content -LiteralPath (Join-Path $stageRoot 'downloads.jsonl') -Value ($row|ConvertTo-Json -Compress)}}}
  [IO.File]::WriteAllText((Join-Path $stageRoot 'download-progress.json'),(@{total=$total;complete=$complete;failed=$failed;active=$workers.Count;remaining=$tasks.Count}|ConvertTo-Json))
  Start-Sleep -Milliseconds 150
 }
}finally{foreach($job in $workers){$job.shell.Stop();$job.shell.Dispose()};$pool.Close();$pool.Dispose()}
Write-Output "Downloads finished: $complete of $total, failed $failed. Live server/client files unchanged."
