package br.com.jrt.dumpmanager.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DumpFileServiceTest {

  @TempDir Path tempDir;

  @Test
  void shouldCreateDumpFilePathUsingExpectedPattern() throws IOException {
    DumpFileService service = new DumpFileService(tempDir.resolve("dumps"));

    Path dumpFile =
        service.createDumpFilePath(
            "member-portal",
            "psql/prod-eastus-001",
            LocalDateTime.of(2026, 4, 8, 20, 30));

    assertTrue(Files.isDirectory(service.dumpsDirectory()));
    assertTrue(Files.isDirectory(service.databaseDirectory("member-portal")));
    assertEquals("member-portal", dumpFile.getParent().getFileName().toString());
    assertEquals("psql_prod-eastus-001-2026-04-08_20-30.sql", dumpFile.getFileName().toString());
  }

  @Test
  void shouldListAllSqlFilesRecursivelySortedByRelativePath() throws IOException {
    DumpFileService service = new DumpFileService(tempDir.resolve("dumps"));
    service.ensureDumpsDirectoryExists();
    Files.createDirectories(service.databaseDirectory("member-portal"));
    Files.createDirectories(service.databaseDirectory("directus"));

    Files.writeString(service.databaseDirectory("member-portal").resolve("b-dump.sql"), "select 1;");
    Files.writeString(service.databaseDirectory("directus").resolve("a-dump.sql"), "select 2;");
    Files.writeString(service.databaseDirectory("member-portal").resolve("ignore.txt"), "noop");

    List<Path> dumpFiles = service.listAllDumpFiles();

    assertEquals(2, dumpFiles.size());
    assertEquals("directus/a-dump.sql", service.relativeDumpPath(dumpFiles.get(0)));
    assertEquals("member-portal/b-dump.sql", service.relativeDumpPath(dumpFiles.get(1)));
  }
}

