package br.com.jrt.dumpmanager.cli;

import br.com.jrt.dumpmanager.model.CommandExecutionResult;
import br.com.jrt.dumpmanager.model.DatabaseConnectionConfig;
import br.com.jrt.dumpmanager.model.PgPassEntry;
import br.com.jrt.dumpmanager.service.DatabaseConnectionService;
import br.com.jrt.dumpmanager.service.DumpFileService;
import br.com.jrt.dumpmanager.service.PgPassReader;
import br.com.jrt.dumpmanager.service.PostgresCommandExecutor;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

public class DumpManagerCli {

  private static final DateTimeFormatter DISPLAY_TIME_FORMAT =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

  private final Scanner scanner;
  private final PgPassReader pgPassReader;
  private final DatabaseConnectionService databaseConnectionService;
  private final DumpFileService dumpFileService;
  private final PostgresCommandExecutor commandExecutor;

  public DumpManagerCli(
      Scanner scanner,
      PgPassReader pgPassReader,
      DatabaseConnectionService databaseConnectionService,
      DumpFileService dumpFileService,
      PostgresCommandExecutor commandExecutor) {
    this.scanner = scanner;
    this.pgPassReader = pgPassReader;
    this.databaseConnectionService = databaseConnectionService;
    this.dumpFileService = dumpFileService;
    this.commandExecutor = commandExecutor;
  }

  public void run() {
    try {
      System.out.println("=== Dump Manager PostgreSQL ===");

      Integer action = chooseAction();
      if (action == null || action == 0) {
        System.out.println("Operação cancelada.");
        return;
      }

      switch (action) {
        case 1 -> handleGenerateDump();
        case 2 -> handleRestoreDump();
        default -> System.out.println("Operação cancelada.");
      }
    } catch (IllegalStateException | IOException exception) {
      System.err.printf("[ERRO] %s%n", exception.getMessage());
    }
  }

  private void handleGenerateDump() throws IOException {
    List<PgPassEntry> connections = pgPassReader.readEntries();
    if (connections.isEmpty()) {
      System.out.println("Nenhuma conexão encontrada no arquivo ~/.pgpass.");
      return;
    }

    PgPassEntry selectedConnection = chooseDumpConnection(connections);
    if (selectedConnection == null) {
      return;
    }

    generateDump(selectedConnection);
  }

  private void handleRestoreDump() throws IOException {
    PgPassEntry selectedConnection = chooseRestoreConnection();
    if (selectedConnection == null) {
      return;
    }

    Path selectedDumpFile = chooseDumpFile();
    if (selectedDumpFile == null) {
      return;
    }

    restoreDump(selectedConnection, selectedDumpFile);
  }

  private PgPassEntry chooseDumpConnection(List<PgPassEntry> connections) {
    System.out.println();
    System.out.println("Conexões disponíveis:");
    for (int index = 0; index < connections.size(); index++) {
      System.out.printf("%d - %s%n", index + 1, connections.get(index).database());
    }
    System.out.println("0 - Sair");

    Integer selectedIndex = promptForNumber("Escolha uma conexão: ", 0, connections.size());
    if (selectedIndex == null || selectedIndex == 0) {
      System.out.println("Operação cancelada.");
      return null;
    }

    return connections.get(selectedIndex - 1);
  }

  private PgPassEntry chooseRestoreConnection() throws IOException {
    List<DatabaseConnectionConfig> connections = databaseConnectionService.readConnections();

    System.out.println();
    System.out.println("Destinos disponíveis para restore:");
    for (int index = 0; index < connections.size(); index++) {
      System.out.printf("%d - %s%n", index + 1, connections.get(index).menuLabel());
    }

    int registerOption = connections.size() + 1;
    System.out.printf("%d - Cadastrar nova%n", registerOption);
    System.out.println("0 - Sair");

    Integer selectedIndex =
        promptForNumber("Escolha um destino para restore: ", 0, registerOption);

    if (selectedIndex == null || selectedIndex == 0) {
      System.out.println("Operação cancelada.");
      return null;
    }

    if (selectedIndex == registerOption) {
      DatabaseConnectionConfig newConnection = promptNewRestoreConnection();
      if (newConnection == null) {
        System.out.println("Operação cancelada.");
        return null;
      }

      Path savedFile = databaseConnectionService.saveConnection(newConnection);
      System.out.printf("[INFO] Conexão salva em %s%n", savedFile);
      return newConnection.toPgPassEntry();
    }

    return connections.get(selectedIndex - 1).toPgPassEntry();
  }

  private Integer chooseAction() {
    System.out.println();
    System.out.println("Ação desejada:");
    System.out.println("1 - Gerar dump");
    System.out.println("2 - Restaurar dump");
    System.out.println("0 - Sair");

    return promptForNumber("Escolha uma ação: ", 0, 2);
  }

  private void generateDump(PgPassEntry connection) throws IOException {
    Path outputFile =
        dumpFileService.createDumpFilePath(
            connection.database(), connection.host(), LocalDateTime.now());

    System.out.println();
    System.out.printf("[INFO] Gerando dump para %s%n", connection.toDisplayString());
    System.out.printf("[INFO] Arquivo de saída: %s%n", outputFile);

    CommandExecutionResult result = commandExecutor.executeDump(connection, outputFile);
    printCommandResult(result, "Dump gerado com sucesso: " + outputFile);
  }

  private Path chooseDumpFile() throws IOException {
    List<Path> dumpFiles = dumpFileService.listAllDumpFiles();
    if (dumpFiles.isEmpty()) {
      System.out.printf(
          "[INFO] Nenhum arquivo .sql encontrado em %s.%n", dumpFileService.dumpsDirectory());
      return null;
    }

    System.out.println();
    System.out.println("Arquivos disponíveis para restore:");
    for (int index = 0; index < dumpFiles.size(); index++) {
      Path dumpFile = dumpFiles.get(index);
      String modifiedAt = dumpFileService.lastModifiedAt(dumpFile).format(DISPLAY_TIME_FORMAT);
      System.out.printf(
          "%d - %s (%s)%n",
          index + 1, dumpFileService.relativeDumpPath(dumpFile), modifiedAt);
    }
    System.out.println("0 - Sair");

    Integer selectedIndex = promptForNumber("Escolha um arquivo: ", 0, dumpFiles.size());
    if (selectedIndex == null || selectedIndex == 0) {
      System.out.println("Operação cancelada.");
      return null;
    }

    return dumpFiles.get(selectedIndex - 1);
  }

  private void restoreDump(PgPassEntry connection, Path selectedDumpFile) {
    System.out.println();
    System.out.printf(
        "[INFO] Restaurando %s em %s%n",
        selectedDumpFile.getFileName(), connection.toDisplayString());

    CommandExecutionResult result = commandExecutor.executeRestore(connection, selectedDumpFile);
    printCommandResult(result, "Restore executado com sucesso: " + selectedDumpFile.getFileName());
  }

  private DatabaseConnectionConfig promptNewRestoreConnection() {
    System.out.println();
    System.out.println("Cadastro de nova conexão de restore:");

    String host = promptForText("Host: ");
    if (host == null) {
      return null;
    }

    String port = promptForText("Porta [5432]: ", "5432");
    if (port == null) {
      return null;
    }

    String database = promptForText("Database: ");
    if (database == null) {
      return null;
    }

    String username = promptForText("Usuário: ");
    if (username == null) {
      return null;
    }

    String password = promptForText("Senha: ");
    if (password == null) {
      return null;
    }

    return new DatabaseConnectionConfig(host, port, database, username, password);
  }

  private void printCommandResult(CommandExecutionResult result, String successMessage) {
    System.out.printf("[INFO] Comando executado: %s%n", result.renderedCommand());

    if (result.success()) {
      System.out.printf("[OK] %s%n", successMessage);
      if (!result.output().isBlank()) {
        System.out.println(result.output());
      }
      return;
    }

    System.err.printf("[ERRO] Falha ao executar comando. Exit code: %d%n", result.exitCode());
    if (!result.output().isBlank()) {
      System.err.println(result.output());
    }
  }

  private Integer promptForNumber(String message, int minValue, int maxValue) {
    while (true) {
      System.out.print(message);
      if (!scanner.hasNextLine()) {
        return null;
      }

      String line = scanner.nextLine().trim();
      if (line.isEmpty()) {
        System.out.println("Digite um número válido.");
        continue;
      }

      try {
        int value = Integer.parseInt(line);
        if (value < minValue || value > maxValue) {
          System.out.printf("Digite um número entre %d e %d.%n", minValue, maxValue);
          continue;
        }
        return value;
      } catch (NumberFormatException exception) {
        System.out.println("Digite um número válido.");
      }
    }
  }

  private String promptForText(String message) {
    while (true) {
      System.out.print(message);
      if (!scanner.hasNextLine()) {
        return null;
      }

      String line = scanner.nextLine().trim();
      if (line.isEmpty()) {
        System.out.println("Esse campo é obrigatório.");
        continue;
      }

      return line;
    }
  }

  private String promptForText(String message, String defaultValue) {
    System.out.print(message);
    if (!scanner.hasNextLine()) {
      return null;
    }

    String line = scanner.nextLine().trim();
    return line.isEmpty() ? defaultValue : line;
  }
}

