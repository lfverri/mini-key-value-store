package br.com.lucasverri.shardinho.exception;

public class InvalidEntryException extends IllegalArgumentException {

  private static final long serialVersionUID = 1L;

  public InvalidEntryException(String message) {
    super(message);
  }
}