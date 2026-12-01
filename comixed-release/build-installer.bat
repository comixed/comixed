@echo off

jar xvf ..\release\comixed-release-${project.version}-local.zip
"c:\Program Files (x86)\Inno Setup 6\ISCC.exe" src\main\windows\installer.iss
