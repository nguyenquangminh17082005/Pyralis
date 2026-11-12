@echo off
setlocal
if defined LOCALAPPDATA (
    set "PYRALIS_REVIEW_SAVE=%LOCALAPPDATA%\Pyralis-Review"
) else (
    set "PYRALIS_REVIEW_SAVE=%USERPROFILE%\.pyralis-review"
)
set JAVA_OPTS=%JAVA_OPTS% "-Dpyralis.saveDir=%PYRALIS_REVIEW_SAVE%"
call "%~dp0pyralis.bat" %*
endlocal
