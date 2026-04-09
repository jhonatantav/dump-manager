package br.com.jrt.dumpmanager.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.jrt.dumpmanager.model.CommandExecutionResult;
import br.com.jrt.dumpmanager.model.DatabaseConnectionConfig;
import br.com.jrt.dumpmanager.model.PgPassEntry;
import br.com.jrt.dumpmanager.service.DatabaseConnectionService;
import br.com.jrt.dumpmanager.service.DumpFileService;
import br.com.jrt.dumpmanager.service.PgPassReader;
import br.com.jrt.dumpmanager.service.PostgresCommandExecutor;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DumpManagerCliTest {

  @TempDir Path tempDir;

  @Test
  void shouldCancelWhenUserChoosesZeroOnDumpConnectionMenu() {
    PgPassEntry entry = new PgPassEntry("db.example", "5432", "portal", "app_user", "secret");
    StubPgPassReader pgPassReader =
        new StubPgPassReader(tempDir.resolve(".pgpass"), List.of(entry));
    StubDatabaseConnectionService databaseConnectionService =
        new StubDatabaseConnectionService(tempDir.resolve("databases"), List.of());
    StubDumpFileService dumpFileService = new StubDumpFileService(tempDir.resolve("dumps"));
    StubPostgresCommandExecutor commandExecutor =
        new StubPostgresCommandExecutor(tempDir.resolve(".pgpass"));

    ByteArrayOutputStream output = new ByteArrayOutputStream();
    PrintStream originalOut = System.out;
    try (Scanner scanner = new Scanner("1\n0\n");
        PrintStream capture = new PrintStream(output)) {
      System.setOut(capture);
      DumpManagerCli cli =
          new DumpManagerCli(
              scanner,
              pgPassReader,
              databaseConnectionService,
              dumpFileService,
              commandExecutor);
      cli.run();
    } finally {
      System.setOut(originalOut);
    }

    String console = output.toString();
    assertTrue(console.contains("1 - Gerar dump"));
    assertTrue(console.contains("Conexões disponíveis:"));
    assertTrue(console.contains("1 - portal"));
    assertFalse(console.contains("db.example:5432"));
    assertFalse(console.contains("user=app_user"));
    assertTrue(console.contains("Operação cancelada."));
    assertEquals(0, commandExecutor.dumpExecutions);
    assertEquals(0, commandExecutor.restoreExecutions);
  }

  @Test
  void shouldShowRegisterOptionWhenNoRestoreTargetsExist() {
    StubPgPassReader pgPassReader = new StubPgPassReader(tempDir.resolve(".pgpass"), List.of());
    StubDatabaseConnectionService databaseConnectionService =
        new StubDatabaseConnectionService(tempDir.resolve("databases"), List.of());
    StubDumpFileService dumpFileService = new StubDumpFileService(tempDir.resolve("dumps"));
    StubPostgresCommandExecutor commandExecutor =
        new StubPostgresCommandExecutor(tempDir.resolve(".pgpass"));

    ByteArrayOutputStream output = new ByteArrayOutputStream();
    PrintStream originalOut = System.out;

    try (Scanner scanner = new Scanner("2\n0\n");
        PrintStream capture = new PrintStream(output)) {
      System.setOut(capture);
      DumpManagerCli cli =
          new DumpManagerCli(
              scanner,
              pgPassReader,
              databaseConnectionService,
              dumpFileService,
              commandExecutor);
      cli.run();
    } finally {
      System.setOut(originalOut);
    }

    String console = output.toString();
    assertTrue(console.contains("Destinos disponíveis para restore:"));
    assertTrue(console.contains("1 - Cadastrar nova"));
    assertTrue(console.contains("Operação cancelada."));
    assertEquals(0, commandExecutor.dumpExecutions);
    assertEquals(0, commandExecutor.restoreExecutions);
  }

  private static final class StubPgPassReader extends PgPassReader {

    private final List<PgPassEntry> entries;

    private StubPgPassReader(Path pgPassFile, List<PgPassEntry> entries) {
      super(pgPassFile);
      this.entries = entries;
    }

    @Override
    public List<PgPassEntry> readEntries() {
      return entries;
    }
  }

  private static final class StubDumpFileService extends DumpFileService {

    private StubDumpFileService(Path dumpsDirectory) {
      super(dumpsDirectory);
    }
  }

  private static final class StubDatabaseConnectionService extends DatabaseConnectionService {

    private final List<DatabaseConnectionConfig> connections;

    private StubDatabaseConnectionService(
        Path databasesDirectory, List<DatabaseConnectionConfig> connections) {
      super(databasesDirectory);
      this.connections = connections;
    }

    @Override
    public List<DatabaseConnectionConfig> readConnections() {
      return connections;
    }
  }

  private static final class StubPostgresCommandExecutor extends PostgresCommandExecutor {

    private int dumpExecutions;
    private int restoreExecutions;

    private StubPostgresCommandExecutor(Path pgPassFile) {
      super(pgPassFile);
    }

    @Override
    public CommandExecutionResult executeDump(PgPassEntry entry, Path outputFile) {
      dumpExecutions++;
      return new CommandExecutionResult(List.of("pg_dump"), 0, "");
    }

    @Override
    public CommandExecutionResult executeRestore(PgPassEntry entry, Path dumpFile) {
      restoreExecutions++;
      return new CommandExecutionResult(List.of("psql"), 0, "");
    }
  }
}





