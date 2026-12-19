package br.com.lucasverri.shardinho.store;
import br.com.lucasverri.shardinho.exception.InvalidEntryException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryKeyValueStoreTest {

  private KeyValueStore<String, String> store;

  @BeforeEach
  void setUp() {
    store = new InMemoryKeyValueStore<>();
  }

  @Test
  void putThenGetReturnsStoredValue() {
    store.put("user:1", "Lucas");

    assertEquals(Optional.of("Lucas"), store.get("user:1"));
  }

  @Test
  void getReturnsEmptyWhenKeyDoesNotExist() {
    assertTrue(store.get("missing").isEmpty());
  }

  @Test
  void deleteReturnsValueAndRemovesEntry() {
    store.put("user:1", "Lucas");

    assertEquals(Optional.of("Lucas"), store.delete("user:1"));
    assertTrue(store.get("user:1").isEmpty());
    assertEquals(0, store.size());
  }

  @Test
  void containsKeyAndSizeReflectStoredEntries() {
    store.put("user:1", "Lucas");

    assertTrue(store.containsKey("user:1"));
    assertFalse(store.containsKey("user:2"));
    assertEquals(1, store.size());
  }

  @Test
  void rejectsNullKeys() {
    assertAll(
        () -> assertThrows(InvalidEntryException.class,
            () -> store.get(null)),
        () -> assertThrows(InvalidEntryException.class,
            () -> store.put(null, "Lucas")),
        () -> assertThrows(InvalidEntryException.class,
            () -> store.delete(null)),
        () -> assertThrows(InvalidEntryException.class,
            () -> store.containsKey(null))
    );
  }

  @Test
  void rejectsNullValues() {
    assertThrows(
        InvalidEntryException.class,
        () -> store.put("user:1", null)
    );
  }
}
