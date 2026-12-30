# Run from the extracted source folder with Git and GitHub CLI installed.
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
function Invoke-CheckedCommand($Program, $Parameters) {
    & $Program @Parameters
    if ($LASTEXITCODE -ne 0) { throw "$Program failed. Stopping." }
}
if (-not (Test-Path ".git")) {
    Invoke-CheckedCommand git @("init","-b","main")
    Invoke-CheckedCommand git @("add",".github",".gitignore","admin","android","src","tests","pom.xml","README.md","Publish-Private.ps1")
    Invoke-CheckedCommand git @("-c","user.name=Rural Company","-c","user.email=dev@rural.invalid","commit","-m","Build Rural Company test release")
}
gh auth status
if ($LASTEXITCODE -ne 0) { Invoke-CheckedCommand gh @("auth","login","--web","--git-protocol","https","--scopes","workflow") }
if ((gh api user --jq .login) -ne "vijaysimha0702-prog") { throw "Switch GitHub to vijaysimha0702-prog first." }
Invoke-CheckedCommand gh @("repo","create","vijaysimha0702-prog/Rural-Company","--private","--source=.","--remote=origin","--push")
