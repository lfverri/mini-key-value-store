package br.com.lucasverri.shardinho.wal;

import br.com.lucasverri.shardinho.exception.InvalidEntryException;

public record WalEntry<K, V>(Operation operation, K key, V value) {

  public WalEntry {
    if (operation == null) {
      throw new InvalidEntryException("Operation cannot be null");
    }

    if (key == null) {
      throw new InvalidEntryException("Key cannot be null");
    }

    if (operation == Operation.PUT && value == null) {
      throw new InvalidEntryException("PUT entries must have a value");
    }

    if (operation == Operation.DELETE && value != null) {
      throw new InvalidEntryException("DELETE entries cannot have a value");
    }
  }

  public enum Operation {
    PUT,
    DELETE
  }
}