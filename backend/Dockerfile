# Imagem do backend para o Render. Duas etapas: o Maven so existe na compilacao,
# a imagem final leva apenas o JRE e o jar.

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
# baixa as dependencias antes de copiar o codigo, para o cache do Docker
# reaproveitar essa camada quando so o codigo muda
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
# os testes rodam na maquina do dev; aqui so empacota
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
# nao rodar a aplicacao como root dentro do container
RUN useradd --system --uid 1001 app
COPY --from=build /app/target/*.jar app.jar
USER app
EXPOSE 8080
# limita a memoria pelo tamanho do container (o plano gratuito do Render tem 512 MB)
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
