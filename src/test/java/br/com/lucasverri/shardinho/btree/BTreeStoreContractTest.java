package br.com.lucasverri.shardinho.btree;

import br.com.lucasverri.shardinho.store.KeyValueStore;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BTreeStoreContractTest {

  @Test
  void btreeCanBeUsedThroughKeyValueStoreContract() {
    KeyValueStore<Integer, String> store =
        new BTree<>(2, Comparator.naturalOrder());

    store.put(1, "one");

    assertEquals(Optional.of("one"), store.get(1));
    assertTrue(store.containsKey(1));
    assertEquals(Optional.of("one"), store.delete(1));
    assertFalse(store.containsKey(1));
    assertEquals(0, store.size());
  }
}