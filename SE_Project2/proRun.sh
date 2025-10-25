mvn clean -DskipTests install -e
clear
cd reader-web
mvn jetty:run
