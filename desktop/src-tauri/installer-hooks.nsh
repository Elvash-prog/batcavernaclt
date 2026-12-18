; Preserve an existing opt-in during manual or automatic upgrades.
Var BatCavernaStartupCommand
!macro NSIS_HOOK_PREINSTALL
  ReadRegStr $BatCavernaStartupCommand HKCU "Software\Microsoft\Windows\CurrentVersion\Run" "BatCavernaCLT"
!macroend
!macro NSIS_HOOK_POSTINSTALL
  ${If} $BatCavernaStartupCommand != ""
    WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Run" "BatCavernaCLT" '"$INSTDIR\${MAINBINARYNAME}.exe" --autostart'
  ${EndIf}
  ; Atualizações não recriam os atalhos, e o Windows continuava mostrando o ícone antigo guardado em cache.
  ; Refaz só os atalhos que já existem, apontando para o ícone do programa atualizado.
  ${If} ${FileExists} "$DESKTOP\${PRODUCTNAME}.lnk"
    CreateShortcut "$DESKTOP\${PRODUCTNAME}.lnk" "$INSTDIR\${MAINBINARYNAME}.exe" "" "$INSTDIR\${MAINBINARYNAME}.exe" 0
  ${EndIf}
  ${If} ${FileExists} "$SMPROGRAMS\BatCaverna CLT\${PRODUCTNAME}.lnk"
    CreateShortcut "$SMPROGRAMS\BatCaverna CLT\${PRODUCTNAME}.lnk" "$INSTDIR\${MAINBINARYNAME}.exe" "" "$INSTDIR\${MAINBINARYNAME}.exe" 0
  ${EndIf}
  ; Pede ao Explorer para recarregar os ícones (SHCNE_ASSOCCHANGED).
  System::Call 'shell32::SHChangeNotify(i 0x08000000, i 0, p 0, p 0)'
!macroend
!macro NSIS_HOOK_POSTUNINSTALL
  ${If} $UpdateMode <> 1
    DeleteRegValue HKCU "Software\Microsoft\Windows\CurrentVersion\Run" "BatCavernaCLT"
  ${EndIf}
!macroend
