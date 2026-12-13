Set fso = CreateObject("Scripting.FileSystemObject")
Set WshShell = CreateObject("WScript.Shell")

appDir = fso.GetParentFolderName(WScript.ScriptFullName)
WshShell.CurrentDirectory = appDir

jarPath = appDir & "\MyStrow.jar"
If Not fso.FileExists(jarPath) Then
    jarPath = appDir & "\dist\MyStrow.jar"
End If

WshShell.Run "javaw -jar """ & jarPath & """", 0, False