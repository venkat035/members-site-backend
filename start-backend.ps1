$env:JAVA_HOME='C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
cd 'C:\Users\PC\Videos\git hub repos\members-site-backend'
mvn spring-boot:run -Dspring-boot.run.profiles=dev