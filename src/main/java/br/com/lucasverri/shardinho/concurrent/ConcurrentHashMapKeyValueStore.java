package br.com.lucasverri.shardinho.concurrent;

import br.com.lucasverri.shardinho.exception.InvalidEntryException;
import br.com.lucasverri.shardinho.store.KeyValueStore;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class ConcurrentHashMapKeyValueStore<K, V>
    implements KeyValueStore<K, V> {

  private final ConcurrentMap<K, V> entries = new ConcurrentHashMap<>();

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

  @Override
  public Map<K, V> snapshot() {
    return Map.copyOf(entries);
  }

  private void validateKey(K key) {
    if (key == null) {
      throw new InvalidEntryException("Key cannot be null");
    }
  }

  private void validateValue(V value) {
    if (value == null) {
      throw new InvalidEntryException("Value cannot be null");
    }
  }
}