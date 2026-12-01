Add-Type -AssemblyName System.Drawing
$root = Join-Path $PSScriptRoot 'images-v4'
$raw = Join-Path $PSScriptRoot 'images-v4-ai'
New-Item -ItemType Directory -Path $raw -Force | Out-Null
Get-ChildItem $root -Filter '*.png' | Where-Object {$_.Name -ne '00-总览.png'} | ForEach-Object {if(!(Test-Path (Join-Path $raw $_.Name))){Copy-Item -LiteralPath $_.FullName -Destination (Join-Path $raw $_.Name)}}
$athlete = @('赛事首页','项目列表','我的报名','赛程查询','成绩与积分','个人中心')
$leader = @('赛事首页','本院报名审核','本院统计','赛程查询','成绩与积分','个人中心')
$admin = @('赛事与项目管理','场地与时段','报名复核','赛程管理','成绩管理','账号与院系','公告与统计','个人中心')
$subtitles = @('','查看当届赛事公告与报名进度','筛选比赛项目，查看名额与报名规则','查看项目规则，确认参赛资格后报名','查看本人报名记录及两级审核进度','查询已发布的比赛时间、组次与道次','查询已发布项目成绩与院系团体积分','查看身份信息，维护手机号和登录密码','审核本院报名，通过后提交管理员复核','查看计算机学院有效报名及审核状态','维护赛事规则与项目配置','维护比赛场地和项目候选时段，供管理员生成和调整赛程使用','复核已通过院系初审的报名','生成与调整赛程草稿，校验通过后发布','核对项目总排名，已发布成绩仅可撤销后更正','维护账号、角色和院系信息','发布站内公告，查看报名统计')
function Brush($hex) {New-Object System.Drawing.SolidBrush([System.Drawing.ColorTranslator]::FromHtml($hex))}
function RoundFill($g,$brush,$x,$y,$w,$h,$r=8){
  $p=New-Object System.Drawing.Drawing2D.GraphicsPath
  $d=$r*2
  $p.AddArc($x,$y,$d,$d,180,90);$p.AddArc(($x+$w-$d),$y,$d,$d,270,90)
  $p.AddArc(($x+$w-$d),($y+$h-$d),$d,$d,0,90);$p.AddArc($x,($y+$h-$d),$d,$d,90,90)
  $p.CloseFigure();$g.FillPath($brush,$p);$p.Dispose()
}
function Txt($g,$s,$x,$y,$size=14,$color='#25343A',$bold=$false) {
  $style=[System.Drawing.FontStyle]::Regular
  if($bold){$style=[System.Drawing.FontStyle]::Bold}
  $font=New-Object System.Drawing.Font('Microsoft YaHei',$size,$style,[System.Drawing.GraphicsUnit]::Pixel)
  $b=Brush $color
  $g.DrawString($s,$font,$b,[single]$x,[single]$y)
  $font.Dispose();$b.Dispose()
}
$logo=[System.Drawing.Image]::FromFile((Join-Path $raw '03-项目列表.png'))
foreach($file in (Get-ChildItem $raw -Filter '*.png' | Sort-Object Name)) {
  $num=[int]$file.BaseName.Substring(0,2)
  if($num -eq 1){continue}
  $name=$file.BaseName.Substring(3)
  $img=[System.Drawing.Bitmap]::FromFile($file.FullName)
  $canvas=New-Object System.Drawing.Bitmap(1440,900)
  $g=[System.Drawing.Graphics]::FromImage($canvas)
  $g.SmoothingMode=[System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
  $g.TextRenderingHint=[System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit
  $g.InterpolationMode=[System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
  $g.Clear([System.Drawing.ColorTranslator]::FromHtml('#F2F6F8'))
  $teal=Brush '#0D4A54';$white=Brush '#FFFFFF';$orange=Brush '#F06D22'
  $g.FillRectangle($teal,0,0,220,900)
  $g.FillRectangle($white,220,0,1220,64)
  $pen=New-Object System.Drawing.Pen([System.Drawing.ColorTranslator]::FromHtml('#E4EDF1'),1)
  $g.DrawLine($pen,220,64,1440,64)
  # Common logo graphic sampled once from the approved visual master.
  $g.DrawImage($logo,[System.Drawing.Rectangle]::new(16,18,45,44),[System.Drawing.Rectangle]::new(20,12,83,82),[System.Drawing.GraphicsUnit]::Pixel)
  Txt $g '跃赛' 72 16 25 '#FFFFFF' $true
  Txt $g '高校田径赛事管理系统' 16 73 13 '#E4EDF1'
  $menus=$athlete;$user='张晨'
  if($num -in @(9,10)){$menus=$leader;$user='陈老师'}
  if($num -ge 11){$menus=$admin;$user='管理员'}
  $active=$name
  if($num -eq 4){$active='项目列表'}
  for($j=0;$j -lt $menus.Count;$j++){
    $y=122+$j*48
    if($menus[$j] -eq $active){RoundFill $g $orange 10 $y 200 40 8}
    $iconPen=New-Object System.Drawing.Pen([System.Drawing.ColorTranslator]::FromHtml('#E4EDF1'),1.5)
    $g.DrawRectangle($iconPen,26,($y+12),15,15)
    $g.DrawLine($iconPen,29,($y+17),38,($y+17))
    $g.DrawLine($iconPen,29,($y+22),36,($y+22))
    $iconPen.Dispose()
    Txt $g $menus[$j] 54 ($y+9) 16 '#F3F7F8'
  }
  $status='报名中'
  if($num -in @(12,14)){$status='报名结束'}
  if($num -in @(6,7,15)){$status='比赛中'}
  Txt $g '2027 校园春季运动会' 244 20 20 '#0D4A54' $true
  $pill=Brush '#FFF0E6';RoundFill $g $pill 475 18 82 28 14
  Txt $g $status 485 22 14 '#F06D22'
  Txt $g '2027-04-12 至 04-14' 581 23 14 '#52636A'
  # Fixed bell, avatar, name and dropdown area.
  $uiPen=New-Object System.Drawing.Pen([System.Drawing.ColorTranslator]::FromHtml('#52636A'),1.5)
  $g.DrawArc($uiPen,1225,21,15,16,180,180);$g.DrawLine($uiPen,1225,29,1225,37);$g.DrawLine($uiPen,1240,29,1240,37);$g.DrawLine($uiPen,1223,37,1242,37)
  $avatar=Brush '#E5EDF2';$g.FillEllipse($avatar,1270,16,32,32)
  $g.FillEllipse($white,1281,21,10,10);$g.FillEllipse($white,1276,32,20,12)
  Txt $g $user 1312 23 14
  $g.DrawLine($uiPen,1405,29,1410,34);$g.DrawLine($uiPen,1410,34,1415,29)
  $g.FillRectangle($orange,244,93,4,24)
  Txt $g $name 260 88 22 '#1C3038' $true
  Txt $g $subtitles[$num-1] 244 128 13 '#73838A'
  # Preserve edited page content below the shared heading. Locate its sidebar edge.
  $edge=0
  for($x=0;$x -lt 400;$x++){
    $c=$img.GetPixel($x,100)
    if($c.R -lt 70 -and $c.G -lt 130 -and $c.B -lt 140){$edge=$x}else{if($x -gt 100){break}}
  }
  $left=$edge+20
  $top=210
  if($num -eq 2){$top=90}
  if($num -eq 15){$top=150}
  if($num -in @(4,7,11,16,17)){$top=170}
  $src=[System.Drawing.Rectangle]::new($left,$top,($img.Width-$left-18),($img.Height-$top-16))
  $dest=[System.Drawing.Rectangle]::new(244,162,1172,714)
  $g.DrawImage($img,$dest,$src,[System.Drawing.GraphicsUnit]::Pixel)
  $g.Dispose();$img.Dispose();$teal.Dispose();$white.Dispose();$orange.Dispose();$pill.Dispose();$pen.Dispose();$uiPen.Dispose();$avatar.Dispose()
  $canvas.Save((Join-Path $root $file.Name),[System.Drawing.Imaging.ImageFormat]::Png)
  $canvas.Dispose()
}
$logo.Dispose()
