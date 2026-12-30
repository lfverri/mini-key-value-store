package br.com.lucasverri.shardinho.store;

import br.com.lucasverri.shardinho.exception.InvalidEntryException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryKeyValueStore<K, V> implements KeyValueStore<K, V> {

  private final Map<K, V> entries = new HashMap<>();

  @Override
  public Optional<V> get(K key) {
    validateKey(key);
    return Optional.ofNullable(entries.get(key));
  }

  @Override
  public void put(K key, V value) {
    validateKey(key);
    validateValue(value);
    entries.put(key, value);
  }

  @Override
  public Optional<V> delete(K key) {
    validateKey(key);
    return Optional.ofNullable(entries.remove(key));
  }

  @Override
  public boolean containsKey(K key) {
    validateKey(key);
    return entries.containsKey(key);
  }

  @Override
  public int size() {
    return entries.size();
  }

  private void validateKey(K key) {
    if (key == null) {
      throw new InvalidEntryException("Key cannot be null");
    }
  }

  @Override
  public Map<K, V> snapshot(){
    return Map.copyOf(entries);
  }

  private void validateValue(V value) {
    if (value == null) {
      throw new InvalidEntryException("Value cannot be null");
    }
  }
}