Set fso = CreateObject("Scripting.FileSystemObject")
Set WshShell = CreateObject("WScript.Shell")

appDir = fso.GetParentFolderName(WScript.ScriptFullName)
WshShell.CurrentDirectory = appDir

jarPath = appDir & "\MyStrow.jar"

' 1) Se esiste gia MyStrow.jar ed e aggiornato, usalo direttamente
' 2) Se servono build/aggiornamento ma non c'e JDK, prova a usare dist\MyStrow.jar o build\classes
If NeedsBuild(fso, appDir, jarPath) Then
    ok = CompileStandaloneJar(fso, WshShell, appDir, jarPath)
    If Not ok Or Not fso.FileExists(jarPath) Then
        If fso.FileExists(appDir & "\dist\MyStrow.jar") Then
            fso.CopyFile appDir & "\dist\MyStrow.jar", jarPath, True
        ElseIf fso.FolderExists(appDir & "\build\classes") Then
            jarExe = FindJdkTool(fso, WshShell, "jar.exe")
            If jarExe <> "" Then
                WshShell.Run """" & jarExe & """ cfe """ & jarPath & """ mystrow.MyStrow -C """ & appDir & "\build\classes"" .", 0, True
            End If
        End If
    End If

    If Not fso.FileExists(jarPath) Then
        MsgBox "Per creare MyStrow.jar dai sorgenti serve un JDK con 'javac.exe' e 'jar.exe'." & vbCrLf & vbCrLf & _
               "Sul PC sembra presente solo il runtime Java (senza JDK) oppure il JDK non e stato trovato." & vbCrLf & _
               "Installa un JDK (es. Eclipse Temurin JDK) oppure metti un MyStrow.jar gia compilato in questa cartella.", _
               vbExclamation, "MyStrow - JDK richiesto"
        WScript.Quit 1
    End If
End If

' Crea o aggiorna il collegamento sul Desktop verso questa cartella e questo script
desktopDir = WshShell.SpecialFolders("Desktop")
shortcutPath = desktopDir & "\MyStrow.lnk"

Set shortcut = WshShell.CreateShortcut(shortcutPath)
shortcut.TargetPath = "wscript.exe"
shortcut.Arguments = """" & WScript.ScriptFullName & """"
shortcut.WorkingDirectory = appDir
shortcut.Description = "Avvia MyStrow DMX512 Lighting Controller"

iconIco = appDir & "\mystrow-icon.ico"
iconPng = appDir & "\mystrow-icon.png"
If fso.FileExists(iconIco) Then
    shortcut.IconLocation = iconIco & ",0"
ElseIf fso.FileExists(iconPng) Then
    shortcut.IconLocation = iconPng & ",0"
End If

shortcut.Save

javawExe = FindJdkTool(fso, WshShell, "javaw.exe")
If javawExe = "" Then
    javawExe = "javaw"
End If

WshShell.Run """" & javawExe & """ -jar """ & jarPath & """", 0, False

Function NeedsBuild(fso, baseDir, jarFile)
    NeedsBuild = True
    If Not fso.FileExists(jarFile) Then
        Exit Function
    End If

    Set jarObj = fso.GetFile(jarFile)
    jarDate = jarObj.DateLastModified

    srcDir = baseDir & "\src"
    If Not fso.FolderExists(srcDir) Then
        NeedsBuild = False
        Exit Function
    End If

    If HasNewerJavaFile(fso, fso.GetFolder(srcDir), jarDate) Then
        NeedsBuild = True
    Else
        NeedsBuild = False
    End If
End Function

Function HasNewerJavaFile(fso, folder, refDate)
    HasNewerJavaFile = False
    For Each file In folder.Files
        If LCase(fso.GetExtensionName(file.Name)) = "java" Then
            If file.DateLastModified > refDate Then
                HasNewerJavaFile = True
                Exit Function
            End If
        End If
    Next
    For Each subFolder In folder.SubFolders
        If HasNewerJavaFile(fso, subFolder, refDate) Then
            HasNewerJavaFile = True
            Exit Function
        End If
    Next
End Function

Function CompileStandaloneJar(fso, shell, baseDir, outJar)
    CompileStandaloneJar = False

    javacExe = FindJdkTool(fso, shell, "javac.exe")
    jarExe = FindJdkTool(fso, shell, "jar.exe")
    If javacExe = "" Or jarExe = "" Then
        Exit Function
    End If

    srcDir = baseDir & "\src"
    If Not fso.FolderExists(srcDir) Then
        Exit Function
    End If

    tempBuildDir = baseDir & "\.mystrow_build_tmp"
    If fso.FolderExists(tempBuildDir) Then
        fso.DeleteFolder tempBuildDir, True
    End If
    fso.CreateFolder tempBuildDir

    javaFiles = ""
    CollectJavaFiles fso, fso.GetFolder(srcDir), javaFiles
    If Trim(javaFiles) = "" Then
        Exit Function
    End If

    resDir = srcDir & "\resources"
    If fso.FolderExists(resDir) Then
        fso.CopyFolder resDir, tempBuildDir & "\resources", True
    End If

    compileCmd = """" & javacExe & """ -encoding UTF-8 -d """ & tempBuildDir & """" & javaFiles
    retCompile = shell.Run(compileCmd, 0, True)
    If retCompile <> 0 Then
        Exit Function
    End If

    jarCmd = """" & jarExe & """ cfe """ & outJar & """ mystrow.MyStrow -C """ & tempBuildDir & """ ."
    retJar = shell.Run(jarCmd, 0, True)

    If fso.FolderExists(tempBuildDir) Then
        fso.DeleteFolder tempBuildDir, True
    End If

    If retJar = 0 And fso.FileExists(outJar) Then
        CompileStandaloneJar = True
    End If
End Function

Sub CollectJavaFiles(fso, folder, ByRef acc)
    For Each file In folder.Files
        If LCase(fso.GetExtensionName(file.Name)) = "java" Then
            acc = acc & " """ & file.Path & """"
        End If
    Next
    For Each subFolder In folder.SubFolders
        CollectJavaFiles fso, subFolder, acc
    Next
End Sub

Function FindJdkTool(fso, shell, toolName)
    FindJdkTool = ""

    javaHome = shell.ExpandEnvironmentStrings("%JAVA_HOME%")
    If javaHome <> "" And javaHome <> "%JAVA_HOME%" Then
        candidate = javaHome & "\bin\" & toolName
        If fso.FileExists(candidate) Then
            FindJdkTool = candidate
            Exit Function
        End If
    End If

    roots = Array( _
        shell.ExpandEnvironmentStrings("%ProgramFiles%") & "\Java", _
        shell.ExpandEnvironmentStrings("%ProgramFiles%") & "\Eclipse Adoptium", _
        shell.ExpandEnvironmentStrings("%ProgramFiles%") & "\Microsoft", _
        shell.ExpandEnvironmentStrings("%ProgramFiles%") & "\Zulu", _
        shell.ExpandEnvironmentStrings("%ProgramFiles%") & "\BellSoft", _
        shell.ExpandEnvironmentStrings("%ProgramFiles%") & "\Amazon Corretto", _
        shell.ExpandEnvironmentStrings("%ProgramFiles(x86)%") & "\Java", _
        shell.ExpandEnvironmentStrings("%LocalAppData%") & "\Programs", _
        shell.ExpandEnvironmentStrings("%UserProfile%") & "\.jdks", _
        "C:\Java", _
        "D:\Java" _
    )

    For Each root In roots
        If root <> "" And fso.FolderExists(root) Then
            found = SearchToolInFolder(fso, fso.GetFolder(root), toolName)
            If found <> "" Then
                FindJdkTool = found
                Exit Function
            End If
        End If
    Next
End Function

Function SearchToolInFolder(fso, folder, toolName)
    SearchToolInFolder = ""
    For Each file In folder.Files
        If LCase(file.Name) = LCase(toolName) Then
            SearchToolInFolder = file.Path
            Exit Function
        End If
    Next
    For Each subFolder In folder.SubFolders
        res = SearchToolInFolder(fso, subFolder, toolName)
        If res <> "" Then
            SearchToolInFolder = res
            Exit Function
        End If
    Next
End Function
