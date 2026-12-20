@echo off
rem ReelCap laptop unlock tool. Needs the SAME secret file your phone's ReelCap was built with (see the
rem main README's "Build it yourself" section) - that file is never in this repo, so keep your own copy safe.
set /p SECRETFILE="Path to your own secret file: "
java "%~dp0Unlock.java" "%SECRETFILE%"
pause
