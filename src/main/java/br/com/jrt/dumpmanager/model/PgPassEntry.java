package br.com.jrt.dumpmanager.model;

public record PgPassEntry(String host, String port, String database, String username, String password) {

  public String toDisplayString() {
    return "%s:%s | database=%s | user=%s".formatted(host, port, database, username);
  }
}

