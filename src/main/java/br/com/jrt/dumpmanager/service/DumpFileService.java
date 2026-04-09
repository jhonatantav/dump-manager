package br.com.jrt.dumpmanager.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public class DumpFileService {

  private static final DateTimeFormatter FILE_NAME_FORMAT =
      DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm");

  private final Path dumpsDirectory;

  public DumpFileService(Path dumpsDirectory) {
    this.dumpsDirectory = dumpsDirectory;
  }

  public Path createDumpFilePath(String database, String host, LocalDateTime timestamp)
      throws IOException {
    Path databaseDirectory = databaseDirectory(database);
    Files.createDirectories(databaseDirectory);
    String sanitizedHost = sanitizeForFileName(host);
    String fileName = "%s-%s.sql".formatted(sanitizedHost, timestamp.format(FILE_NAME_FORMAT));
    return databaseDirectory.resolve(fileName);
  }

  public List<Path> listAllDumpFiles() throws IOException {
    ensureDumpsDirectoryExists();
    try (Stream<Path> files = Files.walk(dumpsDirectory)) {
      return files
          .filter(Files::isRegularFile)
          .filter(path -> path.getFileName().toString().endsWith(".sql"))
          .sorted(Comparator.comparing(this::relativeDumpPath))
          .toList();
    }
  }

  public LocalDateTime lastModifiedAt(Path file) throws IOException {
    FileTime fileTime = Files.getLastModifiedTime(file);
    Instant instant = fileTime.toInstant();
    return LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
  }

  public Path dumpsDirectory() {
    return dumpsDirectory;
  }

  public void ensureDumpsDirectoryExists() throws IOException {
    Files.createDirectories(dumpsDirectory);
  }

  public Path databaseDirectory(String database) {
    return dumpsDirectory.resolve(sanitizeForFileName(database));
  }

  public String relativeDumpPath(Path dumpFile) {
    return dumpsDirectory.relativize(dumpFile).toString();
  }

  private String sanitizeForFileName(String value) {
    return value.replaceAll("[^a-zA-Z0-9._-]", "_");
  }
}

