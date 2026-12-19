package br.com.lucasverri.shardinho.store;

import java.util.Optional;

public interface KeyValueStore<K, V> {

  Optional<V> get(K key);

  void put(K key, V value);

  Optional<V> delete(K key);

  boolean containsKey(K key);

  int size();
}