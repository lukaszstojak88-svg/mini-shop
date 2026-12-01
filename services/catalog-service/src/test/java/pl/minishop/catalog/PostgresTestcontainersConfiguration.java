package pl.minishop.catalog;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/** Real PostgreSQL for integration tests – the same image as in docker-compose. */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresTestcontainersConfiguration {

  public static final DockerImageName POSTGRES_IMAGE = DockerImageName.parse("postgres:18.7");

  @Bean
  @ServiceConnection
  PostgreSQLContainer postgresContainer() {
    return new PostgreSQLContainer(POSTGRES_IMAGE);
  }
}
