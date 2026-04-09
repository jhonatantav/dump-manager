package br.com.jrt.dumpmanager.service;

import br.com.jrt.dumpmanager.model.PgPassEntry;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class PgPassReader {

  private final Path pgPassFile;

  public PgPassReader(Path pgPassFile) {
    this.pgPassFile = pgPassFile;
  }

  public List<PgPassEntry> readEntries() {
    if (Files.notExists(pgPassFile)) {
      throw new IllegalStateException("Arquivo ~/.pgpass não encontrado em: " + pgPassFile);
    }

    try {
      List<PgPassEntry> entries = new ArrayList<>();
      List<String> lines = Files.readAllLines(pgPassFile);
      for (int lineNumber = 0; lineNumber < lines.size(); lineNumber++) {
        String line = lines.get(lineNumber).trim();
        if (line.isEmpty() || line.startsWith("#")) {
          continue;
        }
        entries.add(parseLine(line, lineNumber + 1));
      }

      entries.sort(
          Comparator.comparing(PgPassEntry::host)
              .thenComparing(PgPassEntry::port)
              .thenComparing(PgPassEntry::database)
              .thenComparing(PgPassEntry::username));
      return entries;
    } catch (IOException exception) {
      throw new IllegalStateException("Não foi possível ler o arquivo ~/.pgpass: " + pgPassFile, exception);
    }
  }

  PgPassEntry parseLine(String line, int lineNumber) {
    List<String> parts = splitPgPassLine(line);
    if (parts.size() != 5) {
      throw new IllegalStateException(
          "Linha inválida no ~/.pgpass (linha %d): esperado host:porta:database:usuario:senha"
              .formatted(lineNumber));
    }

    return new PgPassEntry(parts.get(0), parts.get(1), parts.get(2), parts.get(3), parts.get(4));
  }

  static List<String> splitPgPassLine(String line) {
    List<String> parts = new ArrayList<>();
    StringBuilder current = new StringBuilder();

    for (int index = 0; index < line.length(); index++) {
      char currentChar = line.charAt(index);
      if (currentChar == '\\') {
        if (index + 1 < line.length()) {
          char nextChar = line.charAt(index + 1);
          if (nextChar == ':' || nextChar == '\\') {
            current.append(nextChar);
            index++;
            continue;
          }
        }
        current.append(currentChar);
        continue;
      }

      if (currentChar == ':') {
        parts.add(current.toString());
        current.setLength(0);
        continue;
      }

      current.append(currentChar);
    }

    parts.add(current.toString());
    return parts;
  }
}

