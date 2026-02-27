FROM azul/zulu-openjdk:21
RUN apt-get update && apt-get install -y libfreetype6 libfontconfig wget unzip
WORKDIR /analyzer
COPY build/libs/*T.jar app.jar
COPY THIRD_PARTY_LICENSES.txt THIRD_PARTY_LICENSES.txt
COPY LICENSE LICENSE
RUN wget "https://cdn.azul.com/gcla/25.02.0/GCLogAnalyzer-25.02.0-ca.zip"
RUN unzip GCLogAnalyzer-25.02.0-ca.zip && rm GCLogAnalyzer-25.02.0-ca.zip
RUN ls -la GCLogAnalyzer-25.02.0-ca
RUN mv GCLogAnalyzer-25.02.0-ca/GCLogAnalyzer-25.02.0-ca.jar GCLogAnalyzer2.jar
ENV GCLA_HOME="/analyzer/GCLogAnalyzer2.jar"
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]