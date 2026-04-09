package br.com.jrt.dumpmanager;

import br.com.jrt.dumpmanager.cli.DumpManagerCli;
import br.com.jrt.dumpmanager.service.DatabaseConnectionService;
import br.com.jrt.dumpmanager.service.DumpFileService;
import br.com.jrt.dumpmanager.service.PgPassReader;
import br.com.jrt.dumpmanager.service.PostgresCommandExecutor;
import java.nio.file.Path;
import java.util.Scanner;

public final class DumpManagerApplication {

  private DumpManagerApplication() {}

  public static void main(String[] args) {
    Path pgPassFile = Path.of(System.getProperty("user.home"), ".pgpass");
    Path dumpsDirectory = Path.of("dumps").toAbsolutePath().normalize();
    Path databasesDirectory = Path.of("databases").toAbsolutePath().normalize();

    PgPassReader pgPassReader = new PgPassReader(pgPassFile);
    DatabaseConnectionService databaseConnectionService =
        new DatabaseConnectionService(databasesDirectory);
    DumpFileService dumpFileService = new DumpFileService(dumpsDirectory);
    PostgresCommandExecutor commandExecutor = new PostgresCommandExecutor(pgPassFile);

    try (Scanner scanner = new Scanner(System.in)) {
      new DumpManagerCli(
              scanner,
              pgPassReader,
              databaseConnectionService,
              dumpFileService,
              commandExecutor)
          .run();
    }
  }
}

