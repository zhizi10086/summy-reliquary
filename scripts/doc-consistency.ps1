# 文档一致性校验（只读脚本，1.7.10 新增）
#
# 用途：README 与两份桌面台账里的"版本号 / 关键数字"必须与**代码与资源实测**一致；
# 本脚本只读、不改任何文件，发现不一致时以退出码 1 报出差异。
#
# 用法：
#   powershell -ExecutionPolicy Bypass -File scripts/doc-consistency.ps1
#   powershell -ExecutionPolicy Bypass -File scripts/doc-consistency.ps1 -LedgerDir 'C:\Users\xxx\Desktop'

param(
    [string]$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path,
    # 台账默认在仓库内的 docs/（clone 下来也能跑）；想指向桌面台账用 -LedgerDir 覆盖
    [string]$LedgerDir = (Join-Path (Resolve-Path (Join-Path $PSScriptRoot '..')).Path 'docs')
)

$ErrorActionPreference = 'Stop'
$problems = New-Object System.Collections.ArrayList

function Add-Problem([string]$message) {
    [void]$problems.Add($message)
    Write-Host ("  ✗ " + $message) -ForegroundColor Red
}

function Check-Contains([string]$file, [string]$label, [string]$needle, [string]$expected) {
    if (-not (Test-Path -LiteralPath $file)) {
        Add-Problem ("找不到文件：" + $file)
        return
    }
    $text = [System.IO.File]::ReadAllText($file)
    if (-not $text.Contains($needle)) {
        Add-Problem ("$label 缺少「$needle」（应为 $expected；文件：$file）")
    }
}

# ==================== 实测真值 ====================
$mainJava = Join-Path $ProjectRoot 'src\main\java\com\summy\reliquary\SummyReliquary.java'
$configJava = Join-Path $ProjectRoot 'src\main\java\com\summy\reliquary\config\ReliquaryConfig.java'
$netJava = Join-Path $ProjectRoot 'src\main\java\com\summy\reliquary\net\ReliquaryNetworking.java'
$recipeDirName = if (Test-Path -LiteralPath (Join-Path $ProjectRoot 'src\main\resources\data\summy-reliquary\recipes')) { 'recipes' } else { 'recipe' }
$recipeDir = Join-Path $ProjectRoot ('src\main\resources\data\summy-reliquary\' + $recipeDirName)

$itemCount = (Select-String -Path $mainJava -Pattern 'ITEMS\.register\("').Count
$tabCount = (Select-String -Path $mainJava -Pattern 'out\.accept\(').Count
$recipeCount = (Get-ChildItem -LiteralPath $recipeDir -Filter '*.json').Count
# 进度数与配置键数都从源码/资源实测（1.7.10 收尾起不再硬编码）
$advancementDirName = if (Test-Path -LiteralPath (Join-Path $ProjectRoot 'src\main\resources\data\summy-reliquary\advancements')) { 'advancements' } else { 'advancement' }
$advancementDir = Join-Path $ProjectRoot ('src\main\resources\data\summy-reliquary\' + $advancementDirName)
$advancementCount = (Get-ChildItem -LiteralPath $advancementDir -Filter '*.json').Count
$configSource = [System.IO.File]::ReadAllText($configJava)
$sectionCount = [regex]::Matches($configSource, '\.push\("[a-z0-9_]+"\)').Count
$rootSections = [regex]::Matches($configSource, '\.translation\("config\.summy_reliquary\.group\.([a-z0-9_]+)"\)') |
    ForEach-Object { $_.Groups[1].Value }
# 列表等定义方法也计入配置键数，同名的不同路径各计一个。
$configKeyCount = [regex]::Matches($configSource, '\.define\w*\(\s*"').Count
# 掉落配置按材料重复注册，每档动态生成概率和名单两个键。
$dropConfigJava = Join-Path (Split-Path $configJava) 'RareMaterialDropConfig.java'
$dropConfigSource = [System.IO.File]::ReadAllText($dropConfigJava)
$dropConfigCount = [regex]::Matches($configSource, '\bnew\s+RareMaterialDropConfig\(\s*builder\s*,').Count
$dropTierLoop = [regex]::Match($dropConfigSource, 'for\s*\(\s*Tier\s+tier\s*:\s*List\.of\(([^)]*)\)')
$dropTierCount = [regex]::Matches($dropTierLoop.Groups[1].Value, '\bTier\.\w+').Count
$dropKeysPerTier = [regex]::Matches($dropConfigSource, '\.define\w*\(\s*(?:chanceKey|entitiesKey)\s*,').Count
if ($dropConfigCount -eq 0 -or $dropTierCount -eq 0 -or $dropKeysPerTier -eq 0) {
    Add-Problem '无法识别掉落分档配置的定义，请核对配置键统计规则。'
}
$configKeyCount += $dropConfigCount * $dropTierCount * $dropKeysPerTier

# 单段键数（例：golden_razor 段）：取 `.push("<段名>")` 到下一个 `builder.pop()` 之间的 `.define*` 数
function Get-SectionKeyCount([string]$path, [string]$section) {
    $text = [System.IO.File]::ReadAllText($path)
    $start = $text.IndexOf('.push("' + $section + '")')
    if ($start -lt 0) { return 0 }
    $end = $text.IndexOf('builder.pop()', $start)
    if ($end -lt 0) { $end = $text.Length }
    return ([regex]::Matches($text.Substring($start, $end - $start), '\.define(?:InRange|Enum|Int|Boolean|Double)?\("')).Count
}

$razorKeys = Get-SectionKeyCount $configJava 'golden_razor'
$protocol = ((Select-String -Path $netJava -Pattern 'VERSION\s*=\s*"([^"]+)"' | Select-Object -First 1).Matches[0].Groups[1].Value)

Write-Host ('实测：物品 {0} / 创造页 {1} / 配方 {2} / 进度 {3} / 配置段 {4} / 配置键 {5}（golden_razor {6}） / 协议 "{7}"' -f `
        $itemCount, $tabCount, $recipeCount, $advancementCount, $sectionCount, $configKeyCount, $razorKeys, $protocol)

# ==================== 与文档比对 ====================
$readme = Join-Path $ProjectRoot 'README.md'
$progress = Join-Path $LedgerDir 'SummyReliquary-进度文档-2.0.0-forge.md'
$events = Join-Path $LedgerDir 'SummyReliquary-事件文本与触发关系-2.0.0.md'

$properties = Join-Path $ProjectRoot 'gradle.properties'
$version = (Select-String -LiteralPath $properties -Pattern '^mod_version=(\S+)$').Matches[0].Groups[1].Value
$versionHeading = '## ' + $version + ' 变更'

Write-Host '检查 README…'
Check-Contains $readme 'README' $versionHeading '当前版本小节'
Check-Contains $readme 'README' ('当前版本：`' + $version + '`') '顶部版本号'
Check-Contains $readme 'README' ("注册物品 / 创造页 / 配方 / 进度为（**" + $itemCount + " / " + $tabCount + " / " + $recipeCount + " / " + $advancementCount + "**）") '物品 / 创造页 / 配方 / 进度数'
# 1.8.0：创造页与配方数已并入上一条断言
# 1.8.0：配方数已并入上一条断言
Check-Contains $readme 'README' '定值真伤增伤转正' '2.0.0 关键口径'

Write-Host '检查《进度文档》…'
Check-Contains $progress '进度文档' ("## 2. 内容总表（" + $itemCount + " 件已注册物品）") '第 2 章标题的物品数'
Check-Contains $progress '进度文档' '版本 2.0.0-forge' '第 14 章版本号'
Check-Contains $progress '进度文档' ("$sectionCount 个配置段 / $configKeyCount 个键") '配置段总览（简介）'
Check-Contains $progress '进度文档' ("注册物品 **" + $itemCount + "**、进度 **" + $advancementCount + "**、配方 **" + $recipeCount + "**、配置段 **" + $sectionCount + "**") '当前计数行'
Check-Contains $progress '进度文档' '实例 config 因历史残留键' '配置键数的实例口径说明'
Check-Contains $progress '进度文档' ('`[shadow_dash]`（**1.7.5 新增，14 键**）') '配置清单·shadow_dash 段'
Check-Contains $progress '进度文档' ('`[golden_razor]`（**1.7.10 新增，' + $razorKeys + ' 键**）') '配置清单·golden_razor 段'
Check-Contains $progress '进度文档' 'GenesisUsedMessage' '网络章节·创世纪动画包'
Check-Contains $progress '进度文档' 'doc-consistency.ps1' '第 11 章·本脚本的用法'

Write-Host '检查致谢与二创声明…'
$credits = Join-Path $ProjectRoot 'CREDITS.md'
$modsTomlName = if (Test-Path -LiteralPath (Join-Path $ProjectRoot 'src\main\resources\META-INF\mods.toml')) { 'mods.toml' } else { 'neoforge.mods.toml' }
$modsToml = Join-Path $ProjectRoot ('src\main\resources\META-INF\' + $modsTomlName)
Check-Contains $readme 'README' '## 致谢与免责声明' '致谢与免责声明小节'
Check-Contains $readme 'README' 'The Binding of Isaac' '《以撒的结合》致谢'
Check-Contains $readme 'README' '525277385@qq.com' '联系邮箱'
Check-Contains $credits 'CREDITS' 'The Binding of Isaac' '《以撒的结合》致谢'
Check-Contains $credits 'CREDITS' '自定义许可' '自定义许可口径'
Check-Contains $credits 'CREDITS' '禁止任何商业用途' '禁商用条款'
Check-Contains $credits 'CREDITS' '525277385@qq.com' '联系邮箱'
Check-Contains $modsToml 'mods.toml' 'The Binding of Isaac' '游戏内描述的二创说明'
Check-Contains $progress '进度文档' '525277385@qq.com' '二创与致谢指引'

Write-Host '检查《事件文本与触发关系》…'
Check-Contains $events '事件台账' '（2.0.0-forge）' '版本行'
Check-Contains $events '事件台账' '### 1.39 金刀片（1.7.10）' '金刀片文案小节'
Check-Contains $events '事件台账' '灰正体尾行' '700 台词的口径'

Write-Host '检查 README 去历史与 CHANGELOG…'
$changelog = Join-Path $ProjectRoot 'CHANGELOG.md'
Check-Contains $changelog 'CHANGELOG' $versionHeading '当前版本小节'
Check-Contains $changelog 'CHANGELOG' '## 1.4.4 变更' '最老版本小节'
$readmeText = [System.IO.File]::ReadAllText($readme)
foreach ($old in @('## 1.7.9 变更', '## 1.6.10 变更', '## 1.4.4 变更')) {
    if ($readmeText.Contains($old)) {
        Add-Problem ("README 仍含历史小节「$old」（历史记录应只在 CHANGELOG.md）")
    }
}

Write-Host '检查省略号规范…'
foreach ($file in @($readme, $changelog, $credits, $progress, $events)) {
    if (-not (Test-Path -LiteralPath $file)) { continue }
    $text = [System.IO.File]::ReadAllText($file)
    if ([regex]::Matches($text, '(?<!…)(…)(?!…)').Count -gt 0) {
        Add-Problem ("中文文档里仍有单字符省略号「…」（应写成「……」）：" + $file)
    }
    if ($text.Contains('.......')) {
        Add-Problem ("文档里出现 7 个点的省略号（应写成「……」）：" + $file)
    }
}
foreach ($lang in @('zh_cn', 'en_us')) {
    $langPath = Join-Path $ProjectRoot ("src\main\resources\assets\summy-reliquary\lang\" + $lang + ".json")
    if (-not (Test-Path -LiteralPath $langPath)) { continue }
    $langText = [System.IO.File]::ReadAllText($langPath)
    if ([regex]::Matches($langText, '(?<!…)(…)(?!…)').Count -gt 0) {
        Add-Problem ($lang + ".json 里仍有单字符省略号「…」")
    }
    if ($langText.Contains('....')) {
        Add-Problem ($lang + ".json 里出现 4 个及以上连续的点（英文应写 3 个点）")
    }
}

Write-Host '检查 README 配置章覆盖…'
$missingSections = @($rootSections | Where-Object { $readmeText -notmatch ('\[' + [regex]::Escape($_) + '\]') })
if ($missingSections.Count -gt 0) {
    Add-Problem ("README 配置章缺少一级目录：" + ($missingSections -join ', '))
}

Write-Host '检查 README 结构（概述 / 进度表 / 旧表述）…'
Check-Contains $readme 'README' '## 模组概述' '模组概述小节'
foreach ($ach in @('遗物：七罪', '成交', '新鲜灵魂', '黑暗秘典', '兽印', '夜魇', '恶魔之焰', '魔眼', '魔王', '终焉')) {
    Check-Contains $readme 'README' $ach ('进度表条目「' + $ach + '」')
}
Check-Contains $readme 'README' '**恶魔体系**' '恶魔体系说明'
Check-Contains $readme 'README' '近乎完美' '新成就「近乎完美」'
Check-Contains $readme 'README' '佩戴率' '纯洁无瑕佩戴率判据'
Check-Contains $readme 'README' 'flawless_min_wearing_percent' '佩戴率配置键'
Check-Contains $progress '进度文档' '近乎完美' '新成就「近乎完美」'
Check-Contains $readme 'README' '**灵台三件套的合成表**' '灵台三件套正式配方'
$staleTexts = @{
    '最多 5 心' = '黑心固定上限的旧口径'
    '上限 5 颗' = '黑心固定上限的旧口径'
    '上限为 5 心' = '黑心固定上限的旧口径'
    '（占位材料）' = '灵台三件套的占位配方'
    '不清恶魔线' = '创世纪不清恶魔线的旧口径'
    '撤销本模组全部进度' = '创世纪撤销进度的旧口径'
}
foreach ($pair in $staleTexts.GetEnumerator()) {
    foreach ($file in @($readme, $progress, $events)) {
        if (-not (Test-Path -LiteralPath $file)) { continue }
        $text = [System.IO.File]::ReadAllText($file)
        if ($text.Contains($pair.Key)) {
            Add-Problem ("仍有旧表述「" + $pair.Key + "」（" + $pair.Value + "）：" + $file)
        }
    }
}

# ==================== 结果 ====================
if ($problems.Count -eq 0) {
    Write-Host '文档一致性校验：全部通过 ✓' -ForegroundColor Green
    exit 0
}
Write-Host ("文档一致性校验：发现 " + $problems.Count + " 处不一致 ✗") -ForegroundColor Red
exit 1
