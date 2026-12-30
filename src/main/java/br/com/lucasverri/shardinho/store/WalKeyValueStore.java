package br.com.lucasverri.shardinho.store;

import br.com.lucasverri.shardinho.exception.InvalidEntryException;
import br.com.lucasverri.shardinho.wal.WalEntry;
import br.com.lucasverri.shardinho.wal.WriteAheadLog;
import java.security.PublicKey;
import java.util.Map;
import java.util.Optional;

public class WalKeyValueStore<K, V> implements KeyValueStore<K, V> {

  private final KeyValueStore<K, V> delegate;
  private final WriteAheadLog<K, V> wal;

  public WalKeyValueStore(
      KeyValueStore<K, V> delegate,
      WriteAheadLog<K, V> wal
  ) {
    if (delegate == null) {
      throw new InvalidEntryException("Delegate store cannot be null");
    }

    if (wal == null) {
      throw new InvalidEntryException("WAL cannot be null");
    }

    this.delegate = delegate;
    this.wal = wal;

    replayLog();
  }

  @Override
  public Optional<V> get(K key) {
    return delegate.get(key);
  }

  @Override
  public void put(K key, V value) {
    WalEntry<K, V> entry = new WalEntry<>(
        WalEntry.Operation.PUT,
        key,
        value
    );

    wal.append(entry);
    delegate.put(key, value);
  }

  @Override
  public Optional<V> delete(K key) {
    Optional<V> existingValue = delegate.get(key);

    if (existingValue.isEmpty()) {
      return Optional.empty();
    }

    WalEntry<K, V> entry = new WalEntry<>(
        WalEntry.Operation.DELETE,
        key,
        null
    );

    wal.append(entry);
    delegate.delete(key);

    return existingValue;
  }

  @Override
  public boolean containsKey(K key) {
    return delegate.containsKey(key);
  }

  @Override
  public int size() {
    return delegate.size();
  }

  @Override
  public Map<K, V> snapshot(){
    return delegate.snapshot();
  }

  private void replayLog() {
    for (WalEntry<K, V> entry : wal.readAll()) {
      switch (entry.operation()) {
        case PUT -> delegate.put(entry.key(), entry.value());
        case DELETE -> delegate.delete(entry.key());
      }
    }
  }
}