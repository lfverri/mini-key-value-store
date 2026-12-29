package br.com.lucasverri.shardinho.concurrent;

import br.com.lucasverri.shardinho.store.InMemoryKeyValueStore;
import br.com.lucasverri.shardinho.store.KeyValueStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReadWriteLockedKeyValueStoreTest {

  private KeyValueStore<Integer, String> store;

  @BeforeEach
  void setUp() {
    store = new ReadWriteLockedKeyValueStore<>(
        new InMemoryKeyValueStore<>()
    );
  }

  @Test
  void handlesConcurrentPutsAndReads() throws Exception {
    int entryCount = 500;
    List<Callable<Void>> tasks = new ArrayList<>();

    for (int key = 0; key < entryCount; key++) {
      int currentKey = key;

      tasks.add(() -> {
        String value = "value-" + currentKey;
        store.put(currentKey, value);
        assertEquals(value, store.get(currentKey).orElseThrow());
        return null;
      });
    }

    try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
      List<Future<Void>> futures = executor.invokeAll(tasks);

      for (Future<Void> future : futures) {
        future.get();
      }
    }

    assertEquals(entryCount, store.size());

    for (int key = 0; key < entryCount; key++) {
      assertEquals("value-" + key, store.get(key).orElseThrow());
    }
  }
}