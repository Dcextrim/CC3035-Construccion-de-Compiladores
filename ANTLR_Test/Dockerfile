# Dockerfile for ANTLR 4 (ANother Tool for Language Recognition)
# https://www.antlr.org  |  https://github.com/antlr/antlr4

FROM eclipse-temurin:17-jdk-jammy

# ANTLR version to install
ARG ANTLR_VERSION=4.13.2

# Avoid interactive prompts during package installation
ENV DEBIAN_FRONTEND=noninteractive

# Install tools needed to fetch the ANTLR jar
RUN apt-get update && apt-get install -y \
    curl \
    ca-certificates \
    && rm -rf /var/lib/apt/lists/*

# Download the "complete" ANTLR jar (tool + Java runtime in one file)
RUN curl -fSL "https://www.antlr.org/download/antlr-${ANTLR_VERSION}-complete.jar" \
    -o "/usr/local/lib/antlr-${ANTLR_VERSION}-complete.jar"

# Put the jar on the classpath so both the ANTLR tool and javac/java can find
# the ANTLR runtime when compiling and running generated parsers.
ENV CLASSPATH=".:/usr/local/lib/antlr-${ANTLR_VERSION}-complete.jar"

# Install the `antlr4` and `grun` wrapper commands
COPY bin/antlr4 /usr/local/bin/antlr4
COPY bin/grun   /usr/local/bin/grun
RUN chmod +x /usr/local/bin/antlr4 /usr/local/bin/grun

# Verify installation
RUN antlr4 || true

# Set up working directory for user files
WORKDIR /workspace

# Keep container running for interactive use
CMD ["sleep", "infinity"]
