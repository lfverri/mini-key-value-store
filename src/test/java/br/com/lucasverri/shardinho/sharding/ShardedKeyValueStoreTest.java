package br.com.lucasverri.shardinho.sharding;

import br.com.lucasverri.shardinho.store.InMemoryKeyValueStore;
import br.com.lucasverri.shardinho.store.KeyValueStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ShardedKeyValueStoreTest {

  private Map<Integer, KeyValueStore<Integer, String>> shards;
  private ShardedKeyValueStore<Integer, String, Integer> store;

  @BeforeEach
  void setUp() {
    shards = new HashMap<>();
    shards.put(0, new InMemoryKeyValueStore<>());
    shards.put(1, new InMemoryKeyValueStore<>());
    shards.put(2, new InMemoryKeyValueStore<>());

    store = new ShardedKeyValueStore<>(
        shards,
        new HashShardRouter<>(3)
    );
  }

  @Test
  void routesOperationsAndAggregatesSizeAcrossShards() {
    store.put(0, "zero");
    store.put(1, "one");
    store.put(2, "two");

    assertEquals(Optional.of("zero"), shards.get(0).get(0));
    assertEquals(Optional.of("one"), shards.get(1).get(1));
    assertEquals(Optional.of("two"), shards.get(2).get(2));
    assertEquals(3, store.size());

    assertEquals(Optional.of("one"), store.delete(1));
    assertEquals(2, store.size());
  }

  @Test
  void failsWhenRouterSelectsAnUnconfiguredShard() {
    Map<Integer, KeyValueStore<Integer, String>> incompleteShards =
        Map.of(0, new InMemoryKeyValueStore<>());

    ShardedKeyValueStore<Integer, String, Integer> incompleteStore =
        new ShardedKeyValueStore<>(
            incompleteShards,
            new HashShardRouter<>(2)
        );

    assertThrows(
        IllegalStateException.class,
        () -> incompleteStore.put(1, "one")
    );
  }
}