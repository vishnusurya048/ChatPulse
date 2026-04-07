@echo off
set JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-17.0.18.8-hotspot
set PATH=%JAVA_HOME%\bin;%PATH%
cd "C:\Users\vikas prajapati\OneDrive\Desktop\ai-chat-app\ai-chat-app"
mvn spring-boot:run
pause