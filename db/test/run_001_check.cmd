@echo off
rem Run db\test\001_check.sql (P046)
rem  - "mysql -e source" ignores --force and stops at the first error -> feed the file through stdin (<)
rem  - stdout + errors go to db\test\001_check_result.txt (the password is never written)
rem  - comments are ASCII only: cmd reads this file before chcp, so Korean here caused a syntax warning
chcp 65001 >nul
cd /d "%~dp0..\.."
echo [001_check] MySQL root password:
"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p --default-character-set=utf8mb4 --force --table < "db\test\001_check.sql" > "db\test\001_check_result.txt" 2>&1
echo [001_check] done - db\test\001_check_result.txt
