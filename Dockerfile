
# Use Java 25 runtime (compatible with Java 24 compiled classes)
FROM eclipse-temurin:25-jre

# Application working directory
WORKDIR /app

# Copy the executable Spring Boot JAR
COPY target/seekr-1.0.0.jar app.jar

# Seekr REST API port
EXPOSE 8080

# Start the application
ENTRYPOINT ["java", "-jar", "app.jar"]
