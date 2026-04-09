package br.com.jrt.dumpmanager.service;

import br.com.jrt.dumpmanager.model.DatabaseConnectionConfig;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

public class DatabaseConnectionService {

  private static final String HOST_KEY = "host";
  private static final String PORT_KEY = "port";
  private static final String DATABASE_KEY = "database";
  private static final String USER_KEY = "user";
  private static final String PASSWORD_KEY = "password";

  private final Path databasesDirectory;

  public DatabaseConnectionService(Path databasesDirectory) {
    this.databasesDirectory = databasesDirectory;
  }

  public List<DatabaseConnectionConfig> readConnections() throws IOException {
    Files.createDirectories(databasesDirectory);

    try (Stream<Path> files = Files.list(databasesDirectory)) {
      return files
          .filter(Files::isRegularFile)
          .filter(path -> path.getFileName().toString().endsWith(".properties"))
          .map(this::readConnectionUnchecked)
          .sorted(
              Comparator.comparing(DatabaseConnectionConfig::database)
                  .thenComparing(DatabaseConnectionConfig::port)
                  .thenComparing(DatabaseConnectionConfig::host))
          .toList();
    }
  }

  public Path saveConnection(DatabaseConnectionConfig connection) throws IOException {
    Files.createDirectories(databasesDirectory);

    Path filePath = databasesDirectory.resolve(fileNameFor(connection));
    Properties properties = new Properties();
    properties.setProperty(HOST_KEY, connection.host());
    properties.setProperty(PORT_KEY, connection.port());
    properties.setProperty(DATABASE_KEY, connection.database());
    properties.setProperty(USER_KEY, connection.username());
    properties.setProperty(PASSWORD_KEY, connection.password());

    try (Writer writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
      properties.store(writer, "Database restore connection");
    }

    return filePath;
  }

  public Path databasesDirectory() {
    return databasesDirectory;
  }

  private DatabaseConnectionConfig readConnectionUnchecked(Path filePath) {
    try {
      return readConnection(filePath);
    } catch (IOException exception) {
      throw new IllegalStateException("Não foi possível ler a conexão em: " + filePath, exception);
    }
  }

  private DatabaseConnectionConfig readConnection(Path filePath) throws IOException {
    Properties properties = new Properties();

    try (Reader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
      properties.load(reader);
    }

    return new DatabaseConnectionConfig(
        required(properties, HOST_KEY, filePath),
        required(properties, PORT_KEY, filePath),
        required(properties, DATABASE_KEY, filePath),
        required(properties, USER_KEY, filePath),
        required(properties, PASSWORD_KEY, filePath));
  }

  private String required(Properties properties, String key, Path filePath) {
    String value = properties.getProperty(key);
    if (value == null || value.isBlank()) {
      throw new IllegalStateException(
          "Arquivo de conexão inválido em %s: campo obrigatório '%s' ausente."
              .formatted(filePath, key));
    }
    return value.trim();
  }

  private String fileNameFor(DatabaseConnectionConfig connection) {
    return "%s-%s-%s.properties"
        .formatted(
            sanitize(connection.database()),
            sanitize(connection.port()),
            sanitize(connection.host()));
  }

  private String sanitize(String value) {
    return value.replaceAll("[^a-zA-Z0-9._-]", "_");
  }
}

