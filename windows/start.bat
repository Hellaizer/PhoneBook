@echo off
cd /d "%~dp0"
java -jar PhoneBook.jar
if errorlevel 1 pause
