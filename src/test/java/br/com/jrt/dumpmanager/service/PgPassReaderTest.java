package br.com.jrt.dumpmanager.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import br.com.jrt.dumpmanager.model.PgPassEntry;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PgPassReaderTest {

  @TempDir Path tempDir;

  @Test
  void shouldReadAndSortConnectionsFromPgPass() throws IOException {
    Path pgPassFile = tempDir.resolve(".pgpass");
    Files.writeString(
        pgPassFile,
        "# comentário\n"
            + "db-b:5432:portal:app_user:secret\n"
            + "db-a:5432:cooper:report_user:secret\n"
            + "\n");

    PgPassReader reader = new PgPassReader(pgPassFile);

    List<PgPassEntry> entries = reader.readEntries();

    assertEquals(2, entries.size());
    assertEquals("db-a", entries.get(0).host());
    assertEquals("cooper", entries.get(0).database());
    assertEquals("report_user", entries.get(0).username());
    assertEquals("db-b", entries.get(1).host());
  }

  @Test
  void shouldHandleEscapedColonAndBackslash() {
    PgPassReader reader = new PgPassReader(tempDir.resolve(".pgpass"));

    PgPassEntry entry =
        reader.parseLine("db\\:prod:5432:data\\\\base:etl\\:user:pa\\:ss", 1);

    assertEquals("db:prod", entry.host());
    assertEquals("5432", entry.port());
    assertEquals("data\\base", entry.database());
    assertEquals("etl:user", entry.username());
    assertEquals("pa:ss", entry.password());
  }

  @Test
  void shouldFailWhenPgPassLineHasInvalidFormat() {
    PgPassReader reader = new PgPassReader(tempDir.resolve(".pgpass"));

    IllegalStateException exception =
        assertThrows(IllegalStateException.class, () -> reader.parseLine("host:5432:db:user", 2));

    assertEquals(
        "Linha inválida no ~/.pgpass (linha 2): esperado host:porta:database:usuario:senha",
        exception.getMessage());
  }
}

