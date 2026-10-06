[CmdletBinding()]
param(
    [string]$Server = 'baaadmin@192.168.1.6',
    [string]$Repository = '/baa-server',
    [string]$Database = 'baa_server'
)
$ErrorActionPreference = 'Stop'
if ($Server -notmatch '^[a-zA-Z0-9_.@:-]+$' -or $Repository -notmatch '^/[a-zA-Z0-9_/-]+$' -or
        $Database -notmatch '^[a-zA-Z_][a-zA-Z0-9_]*$') { throw 'Invalid server parameters' }
$branch = & ssh $Server "git -C $Repository branch --show-current"
if ($LASTEXITCODE -ne 0 -or "$branch".Trim() -ne 'dev') { throw 'Server checkout must already be on dev.' }
& ssh $Server "git -C $Repository pull --ff-only origin dev"
if ($LASTEXITCODE -ne 0) { throw 'Server git pull failed; no deployment performed.' }
& ssh -t $Server "bash $Repository/B-A-Command-System-Server-Core/scripts/deploy-post-uuid.sh $Database"
if ($LASTEXITCODE -ne 0) { throw 'Server deployment failed. Review the reported backup/log paths.' }
