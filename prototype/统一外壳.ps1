Add-Type -AssemblyName System.Drawing
$root = Join-Path $PSScriptRoot 'images-final'
$raw = Join-Path $PSScriptRoot 'source'
New-Item -ItemType Directory -Path $raw -Force | Out-Null
Get-ChildItem $root -Filter '*.png' | Where-Object {$_.Name -ne '00-总览.png'} | ForEach-Object {if(!(Test-Path (Join-Path $raw $_.Name))){Copy-Item -LiteralPath $_.FullName -Destination (Join-Path $raw $_.Name)}}
$athlete = @('赛事首页','项目列表','我的报名','赛程查询','成绩与积分','个人中心')
$leader = @('赛事首页','本院报名审核','本院统计','赛程查询','成绩与积分','个人中心')
$admin = @('赛事首页','赛程查询','成绩与积分','赛事与项目管理','场地与时段','报名复核','赛程管理','成绩管理','账号与院系','公告与统计','操作日志','个人中心')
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
  $runner=New-Object System.Drawing.Pen([System.Drawing.Color]::White,4)
  $runOrange=New-Object System.Drawing.Pen([System.Drawing.ColorTranslator]::FromHtml('#F06D22'),4)
  $g.FillEllipse($white,44,20,9,9)
  $g.DrawLine($runner,42,32,34,43);$g.DrawLine($runner,42,33,52,38);$g.DrawLine($runner,52,38,59,31)
  $g.DrawLine($runOrange,34,43,44,49);$g.DrawLine($runOrange,44,49,33,59)
  $g.DrawLine($runner,34,43,24,48);$g.DrawLine($runner,24,48,18,58)
  $runner.Dispose();$runOrange.Dispose()
  Txt $g '跃赛' 72 16 25 '#FFFFFF' $true
  Txt $g '高校田径赛事报名管理系统' 12 73 12 '#E4EDF1'
  $menus=$athlete;$user='张晨（运动员）'
  if($num -in @(9,10)){$menus=$leader;$user='陈老师（计算机学院领队）'}
  if($num -ge 11){$menus=$admin;$user='管理员（系统管理员）'}
  $active=$name
  if($num -eq 4){$active='项目列表'}
  for($j=0;$j -lt $menus.Count;$j++){
    $y=136+$j*48
    if($num -ge 11){$y=140+$j*44;if($j -ge 3){$y+=24}}
    if($num -ge 11 -and $j -eq 0){Txt $g '通用视图' 20 113 11 '#AAC7CD'}
    if($num -ge 11 -and $j -eq 3){Txt $g '赛事管理' 20 ($y-18) 11 '#AAC7CD'}
    if($menus[$j] -eq $active){RoundFill $g $orange 10 $y 200 40 8}
    $iconPen=New-Object System.Drawing.Pen([System.Drawing.ColorTranslator]::FromHtml('#E4EDF1'),1.5)
    switch -Regex ($menus[$j]) {
      '首页' {$g.DrawLine($iconPen,25,($y+20),34,($y+11));$g.DrawLine($iconPen,34,($y+11),43,($y+20));$g.DrawRectangle($iconPen,28,($y+20),12,10)}
      '赛程' {$g.DrawRectangle($iconPen,26,($y+14),17,15);$g.DrawLine($iconPen,26,($y+19),43,($y+19));$g.DrawLine($iconPen,30,($y+11),30,($y+17));$g.DrawLine($iconPen,39,($y+11),39,($y+17))}
      '成绩|统计' {$g.DrawLine($iconPen,26,($y+29),44,($y+29));$g.DrawRectangle($iconPen,27,($y+22),3,6);$g.DrawRectangle($iconPen,33,($y+17),3,11);$g.DrawRectangle($iconPen,39,($y+12),3,16)}
      '个人|账号' {$g.DrawEllipse($iconPen,30,($y+11),9,9);$g.DrawArc($iconPen,26,($y+22),18,14,180,180)}
      '场地' {$g.DrawEllipse($iconPen,27,($y+11),15,15);$g.DrawLine($iconPen,27,($y+20),34,($y+31));$g.DrawLine($iconPen,42,($y+20),34,($y+31))}
      '审核|复核' {$g.DrawEllipse($iconPen,26,($y+12),18,18);$g.DrawLine($iconPen,30,($y+22),34,($y+26));$g.DrawLine($iconPen,34,($y+26),40,($y+17))}
      '公告' {$g.DrawLine($iconPen,26,($y+20),42,($y+12));$g.DrawLine($iconPen,42,($y+12),42,($y+29));$g.DrawLine($iconPen,42,($y+29),26,($y+23));$g.DrawLine($iconPen,29,($y+24),32,($y+32))}
      '日志' {$g.DrawRectangle($iconPen,26,($y+11),16,20);$g.DrawLine($iconPen,29,($y+17),39,($y+17));$g.DrawLine($iconPen,29,($y+22),39,($y+22));$g.DrawLine($iconPen,29,($y+27),35,($y+27))}
      default {$g.DrawRectangle($iconPen,27,($y+11),16,20);$g.DrawLine($iconPen,30,($y+17),40,($y+17));$g.DrawEllipse($iconPen,31,($y+22),7,5)}
    }
    $iconPen.Dispose()
    Txt $g $menus[$j] 54 ($y+9) 16 '#F3F7F8'
  }
  $status='报名中'
  if($num -in @(12,14)){$status='报名结束'}
  if($num -in @(6,7,15,18)){$status='比赛中'}
  Txt $g '2027 校园春季运动会' 244 20 20 '#0D4A54' $true
  $pill=Brush '#FFF0E6';RoundFill $g $pill 475 18 82 28 14
  Txt $g $status 485 22 14 '#F06D22'
  Txt $g '2027-04-12 至 04-14' 581 23 14 '#52636A'
  # Fixed bell, avatar, name and dropdown area.
  $uiPen=New-Object System.Drawing.Pen([System.Drawing.ColorTranslator]::FromHtml('#52636A'),1.5)
  $g.DrawArc($uiPen,1055,21,15,16,180,180);$g.DrawLine($uiPen,1055,29,1055,37);$g.DrawLine($uiPen,1070,29,1070,37);$g.DrawLine($uiPen,1053,37,1072,37)
  $avatar=Brush '#E5EDF2';$g.FillEllipse($avatar,1100,16,32,32)
  $g.FillEllipse($white,1111,21,10,10);$g.FillEllipse($white,1106,32,20,12)
  Txt $g $user 1140 23 13
  $g.DrawLine($uiPen,1405,29,1410,34);$g.DrawLine($uiPen,1410,34,1415,29)
  $g.FillRectangle($orange,244,93,4,24)
  Txt $g $name 260 88 22 '#1C3038' $true
  $subtitle=$subtitles[$num-1]
  if($num -eq 18){$subtitle='成绩更正追溯示例 · 后续操作时间截面 · 日志只读'}
  Txt $g $subtitle 244 128 13 '#73838A'
  if($num -eq 11){
    RoundFill $g $white 1110 91 130 34 8
    Txt $g '切换届次 ▾' 1122 98 14
    RoundFill $g $orange 1250 91 166 34 8
    Txt $g '＋ 新建赛事' 1270 98 14 '#FFFFFF'
  }
  # Preserve edited page content below the shared heading. Locate its sidebar edge.
  $edge=0
  for($x=0;$x -lt 400;$x++){
    $c=$img.GetPixel($x,100)
    if($c.R -lt 70 -and $c.G -lt 130 -and $c.B -lt 140){$edge=$x}else{if($x -gt 100){break}}
  }
  $left=$edge+20
  $top=170
  if($num -eq 2){$top=170}
  if($num -eq 15){$top=170}
  if($num -in @(4,7,11,16,17)){$top=170}
  $src=[System.Drawing.Rectangle]::new($left,$top,($img.Width-$left-18),($img.Height-$top-16))
  $dest=[System.Drawing.Rectangle]::new(244,174,1172,702)
  $g.DrawImage($img,$dest,$src,[System.Drawing.GraphicsUnit]::Pixel)
  $g.Dispose();$img.Dispose();$teal.Dispose();$white.Dispose();$orange.Dispose();$pill.Dispose();$pen.Dispose();$uiPen.Dispose();$avatar.Dispose()
  $canvas.Save((Join-Path $root $file.Name),[System.Drawing.Imaging.ImageFormat]::Png)
  $canvas.Dispose()
}
$logo.Dispose()

