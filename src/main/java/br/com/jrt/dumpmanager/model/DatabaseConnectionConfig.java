package br.com.jrt.dumpmanager.model;

public record DatabaseConnectionConfig(
    String host, String port, String database, String username, String password) {

  public String menuLabel() {
    return "%s:%s".formatted(database, port);
  }

  public PgPassEntry toPgPassEntry() {
    return new PgPassEntry(host, port, database, username, password);
  }
}

