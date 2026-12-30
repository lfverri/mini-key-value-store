package br.com.lucasverri.shardinho.sharding;

import br.com.lucasverri.shardinho.exception.InvalidEntryException;
import br.com.lucasverri.shardinho.store.KeyValueStore;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class ShardedKeyValueStore<K, V, S> implements KeyValueStore<K, V> {

  private final Map<S, KeyValueStore<K, V>> shards;
  private final ShardRouter<K, S> router;

  public ShardedKeyValueStore(
      Map<S, KeyValueStore<K, V>> shards,
      ShardRouter<K, S> router
  ) {
    if (shards == null || shards.isEmpty()) {
      throw new InvalidEntryException("At least one shard is required");
    }

    if (router == null) {
      throw new InvalidEntryException("Shard router cannot be null");
    }

    this.shards = Map.copyOf(shards);
    this.router = router;
  }

  @Override
  public Optional<V> get(K key) {
    return storeFor(key).get(key);
  }

  @Override
  public void put(K key, V value) {
    storeFor(key).put(key, value);
  }

  @Override
  public Optional<V> delete(K key) {
    return storeFor(key).delete(key);
  }

  @Override
  public boolean containsKey(K key) {
    return storeFor(key).containsKey(key);
  }

  @Override
  public int size() {
    return shards
        .values()
        .stream()
        .mapToInt(KeyValueStore::size)
        .sum();
  }

  @Override
  public Map<K, V> snapshot() {
    Map<K, V> entries = new HashMap<>();

    for (KeyValueStore<K, V> shard : shards.values()) {
      entries.putAll(shard.snapshot());
    }

    return Map.copyOf(entries);
  }

  private KeyValueStore<K, V> storeFor(K key) {
    if (key == null) {
      throw new InvalidEntryException("Key cannot be null");
    }

    S shardId = router.shardFor(key);

    if (shardId == null) {
      throw new IllegalStateException("Router returned a null shard ID");
    }

    KeyValueStore<K, V> shard = shards.get(shardId);

    if (shard == null) {
      throw new IllegalStateException(
          "Router selected an unconfigured shard: " + shardId
      );
    }

    return shard;
  }
}