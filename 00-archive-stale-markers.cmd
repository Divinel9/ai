@echo off
cd /d "%~dp0"
if exist DONE.txt ren DONE.txt DONE__stale_before_dual_codex.txt
if exist EXTERNAL_BLOCKER.txt ren EXTERNAL_BLOCKER.txt EXTERNAL_BLOCKER__stale_before_dual_codex.txt
echo stale marker cleanup finished.
pause
