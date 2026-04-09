package br.com.jrt.dumpmanager.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.jrt.dumpmanager.model.DatabaseConnectionConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DatabaseConnectionServiceTest {

  @TempDir Path tempDir;

  @Test
  void shouldSaveAndReadConnections() throws IOException {
    DatabaseConnectionService service =
        new DatabaseConnectionService(tempDir.resolve("databases"));

    DatabaseConnectionConfig connection =
        new DatabaseConnectionConfig("localhost", "5432", "portal_local", "postgres", "secret");

    Path savedFile = service.saveConnection(connection);
    List<DatabaseConnectionConfig> connections = service.readConnections();

    assertTrue(Files.exists(savedFile));
    assertEquals(1, connections.size());
    assertEquals("localhost", connections.get(0).host());
    assertEquals("5432", connections.get(0).port());
    assertEquals("portal_local", connections.get(0).database());
    assertEquals("postgres", connections.get(0).username());
    assertEquals("secret", connections.get(0).password());
    assertEquals("portal_local:5432", connections.get(0).menuLabel());
  }
}

