package br.com.jrt.dumpmanager.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.jrt.dumpmanager.model.CommandExecutionResult;
import br.com.jrt.dumpmanager.model.PgPassEntry;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PostgresCommandExecutorTest {

  @TempDir Path tempDir;

  @Test
  void shouldExecuteDumpUsingPgPassAndRestoreUsingPasswordEnvironment() throws IOException {
    Path pgPassFile = tempDir.resolve(".pgpass");
    Files.writeString(pgPassFile, "host:5432:database:user:secret\n");

    Path dumpLog = tempDir.resolve("pg_dump.log");
    Path restoreLog = tempDir.resolve("psql.log");
    Path dumpScript = createDumpStub(tempDir.resolve("pg_dump-stub.sh"), dumpLog);
    Path restoreScript = createRestoreStub(tempDir.resolve("psql-stub.sh"), restoreLog);
    Path outputFile = tempDir.resolve("dumps/out.sql");

    PostgresCommandExecutor executor =
        new PostgresCommandExecutor(pgPassFile, dumpScript.toString(), restoreScript.toString(), Map.of());
    PgPassEntry entry = new PgPassEntry("host", "5432", "database", "user", "secret");

    CommandExecutionResult dumpResult = executor.executeDump(entry, outputFile);
    CommandExecutionResult restoreResult = executor.executeRestore(entry, outputFile);

    assertEquals(0, dumpResult.exitCode());
    assertEquals(0, restoreResult.exitCode());
    assertTrue(Files.exists(outputFile));
    assertTrue(Files.readString(outputFile).contains("dump gerado pelo stub"));
    assertTrue(Files.readString(dumpLog).contains("PGPASSFILE=" + pgPassFile));
    assertTrue(Files.readString(dumpLog).contains("-d\ndatabase"));
    assertTrue(Files.readString(restoreLog).contains("PGPASSWORD=secret"));
    assertTrue(Files.readString(restoreLog).contains("-f\n" + outputFile));
  }

  private Path createDumpStub(Path scriptPath, Path logFile) throws IOException {
    Files.writeString(
        scriptPath,
        "#!/bin/sh\n"
            + "printf 'PGPASSFILE=%s\\n' \"$PGPASSFILE\" > '"
            + logFile
            + "'\n"
            + "printf '%s\\n' \"$@\" >> '"
            + logFile
            + "'\n"
            + "while [ $# -gt 0 ]; do\n"
            + "  if [ \"$1\" = \"-f\" ]; then\n"
            + "    shift\n"
            + "    mkdir -p \"$(dirname \"$1\")\"\n"
            + "    printf '%s\\n' '-- dump gerado pelo stub' > \"$1\"\n"
            + "    exit 0\n"
            + "  fi\n"
            + "  shift\n"
            + "done\n"
            + "exit 2\n");
    makeExecutable(scriptPath);
    return scriptPath;
  }

  private Path createRestoreStub(Path scriptPath, Path logFile) throws IOException {
    Files.writeString(
        scriptPath,
        "#!/bin/sh\n"
            + "printf 'PGPASSFILE=%s\\n' \"$PGPASSFILE\" > '"
            + logFile
            + "'\n"
            + "printf 'PGPASSWORD=%s\\n' \"$PGPASSWORD\" >> '"
            + logFile
            + "'\n"
            + "printf '%s\\n' \"$@\" >> '"
            + logFile
            + "'\n"
            + "exit 0\n");
    makeExecutable(scriptPath);
    return scriptPath;
  }

  private void makeExecutable(Path scriptPath) throws IOException {
    Files.setPosixFilePermissions(
        scriptPath,
        Set.of(
            PosixFilePermission.OWNER_READ,
            PosixFilePermission.OWNER_WRITE,
            PosixFilePermission.OWNER_EXECUTE));
  }
}

