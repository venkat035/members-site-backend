@echo off
set JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot
set PATH=%JAVA_HOME%\bin;%PATH%
cd /d "C:\Users\PC\Videos\git hub repos\members-site-backend"
mvn spring-boot:run -Dspring-boot.run.profiles=dev