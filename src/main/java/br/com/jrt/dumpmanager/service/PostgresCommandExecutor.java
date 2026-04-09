package br.com.jrt.dumpmanager.service;

import br.com.jrt.dumpmanager.model.CommandExecutionResult;
import br.com.jrt.dumpmanager.model.PgPassEntry;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class PostgresCommandExecutor {

  private final Path pgPassFile;
  private final String pgDumpCommand;
  private final String psqlCommand;
  private final Map<String, String> additionalEnvironment;

  public PostgresCommandExecutor(Path pgPassFile) {
    this(pgPassFile, "pg_dump", "psql", Map.of());
  }

  public PostgresCommandExecutor(
      Path pgPassFile,
      String pgDumpCommand,
      String psqlCommand,
      Map<String, String> additionalEnvironment) {
    this.pgPassFile = pgPassFile;
    this.pgDumpCommand = pgDumpCommand;
    this.psqlCommand = psqlCommand;
    this.additionalEnvironment = additionalEnvironment;
  }

  public CommandExecutionResult executeDump(PgPassEntry entry, Path outputFile) {
    List<String> command =
        List.of(
            pgDumpCommand,
            "-h",
            entry.host(),
            "-p",
            entry.port(),
            "-U",
            entry.username(),
            "-d",
            entry.database(),
            "-f",
            outputFile.toString());
    return run(command, Map.of("PGPASSFILE", pgPassFile.toString()));
  }

  public CommandExecutionResult executeRestore(PgPassEntry entry, Path dumpFile) {
    List<String> command =
        List.of(
            psqlCommand,
            "-h",
            entry.host(),
            "-p",
            entry.port(),
            "-U",
            entry.username(),
            "-d",
            entry.database(),
            "-f",
            dumpFile.toString());
    return run(command, Map.of("PGPASSWORD", entry.password()));
  }

  private CommandExecutionResult run(
      List<String> command, Map<String, String> environmentOverrides) {
    ProcessBuilder processBuilder = new ProcessBuilder(new ArrayList<>(command));
    processBuilder.redirectErrorStream(true);
    processBuilder.environment().putAll(additionalEnvironment);
    processBuilder.environment().putAll(environmentOverrides);

    try {
      Process process = processBuilder.start();
      String output;
      try (BufferedReader reader =
          new BufferedReader(
              new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
        output = reader.lines().collect(Collectors.joining(System.lineSeparator()));
      }
      int exitCode = process.waitFor();
      return new CommandExecutionResult(command, exitCode, output);
    } catch (IOException exception) {
      return new CommandExecutionResult(
          command, -1, "Não foi possível iniciar o processo: " + exception.getMessage());
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      return new CommandExecutionResult(command, -1, "Execução interrompida.");
    }
  }
}

