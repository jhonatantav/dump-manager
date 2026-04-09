package br.com.jrt.dumpmanager.model;

import java.util.List;

public record CommandExecutionResult(List<String> command, int exitCode, String output) {

  public boolean success() {
    return exitCode == 0;
  }

  public String renderedCommand() {
    return String.join(" ", command);
  }
}

