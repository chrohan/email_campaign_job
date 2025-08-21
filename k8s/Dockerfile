# Use a base image with Java installed
FROM openjdk:23-jdk-slim-bullseye

# Set the working directory in the container
WORKDIR /app

RUN mkdir -p /app/.postgresql

COPY --chown=185 certs/*  /app/.postgresql

# Copy the application JAR file into the container
COPY build/install/* .

# Expose the port your application runs on
EXPOSE 8080

CMD ["./bin/emails-job", "-Djava.net.preferIPv6Addresses=true"]
