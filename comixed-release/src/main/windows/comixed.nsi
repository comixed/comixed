!define NAME "ComiXed"
!define VERSION "${project.version}"
!define SLUG "${NAME} ${VERSION}"

Name "${NAME}"
OutFile "..\..\..\build\distributions\${SLUG} Installer.exe"
DirText "Please select the installation directory for ComiXed"
InstallDir "$PROGRAMFILES\${NAME}"
InstallDirRegKey HKCU "Software\${NAME}" ""
RequestExecutionLevel admin

Section "Install"

    SetOutPath "$INSTDIR\bin"
    File "bin\run.bat"
    File "bin\comixed-app-${project.version}.jar"
    File "bin\comixed-service.exe"
    File "bin\comixed-service.xml"

    SetOutPath "$INSTDIR\lib"
    File "lib\h2*.jar"

    SetOutPath "$INSTDIR\doc"
    File "docs\CONTRIBUTORS.md"
    File "docs\LICENSE"
    File "docs\QUICKSTART.md"
    File "docs\README.md"
    File "docs\UPGRADING.md"

    CreateDirectory "$SMPROGRAMS\ComiXed"
    CreateShortCut "$SMPROGRAMS\ComiXed\ComiXed Server.lnk" "$INSTDIR\bin\run.bat"

    WriteUninstaller "$INSTDIR\Uninstall.exe"

SectionEnd

Section "Uninstall"

    ExecWait '"$INSTDIR\bin\comixed-service.exe" stop'
    ExecWait '"$INSTDIR\bin\comixed-service.exe" uninstall'

    Delete "$SMPROGRAMS\ComiXed\ComiXed Server.lnk"
    RMDir "$SMPROGRAMS\ComiXed"

    Delete "$INSTDIR\Uninstall.exe"
    RMDir /r "$INSTDIR"

    DeleteRegKey HKCU "Software\${NAME}"

SectionEnd
