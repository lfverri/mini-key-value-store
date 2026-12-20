package br.com.lucasverri.shardinho.store;

import br.com.lucasverri.shardinho.serialization.Utf8StringKeyValueCodec;
import br.com.lucasverri.shardinho.wal.WalEntrySerializer;
import br.com.lucasverri.shardinho.wal.WriteAheadLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WalKeyValueStoreTest {

  @TempDir
  Path tempDir;

  private Path walPath;
  private WalKeyValueStore<String, String> store;

  @BeforeEach
  void setUp() {
    walPath = tempDir.resolve("shardinho.wal");
    store = createStore(walPath);
  }

  @Test
  void recoversPutAfterStoreIsRecreated() {
    store.put("user:1", "Lucas");

    WalKeyValueStore<String, String> reopenedStore = createStore(walPath);

    assertEquals(Optional.of("Lucas"), reopenedStore.get("user:1"));
    assertEquals(1, reopenedStore.size());
  }

  @Test
  void recoversDeleteAfterStoreIsRecreated() {
    store.put("user:1", "Lucas");
    assertEquals(Optional.of("Lucas"), store.delete("user:1"));

    WalKeyValueStore<String, String> reopenedStore = createStore(walPath);

    assertTrue(reopenedStore.get("user:1").isEmpty());
    assertEquals(0, reopenedStore.size());
  }

  @Test
  void recoversLatestValueAfterMultiplePuts() {
    store.put("user:1", "Lucas");
    store.put("user:1", "Lucas Verri");

    WalKeyValueStore<String, String> reopenedStore = createStore(walPath);

    assertEquals(Optional.of("Lucas Verri"), reopenedStore.get("user:1"));
    assertEquals(1, reopenedStore.size());
  }

  private WalKeyValueStore<String, String> createStore(Path path) {
    WalEntrySerializer<String, String> serializer =
        new WalEntrySerializer<>(new Utf8StringKeyValueCodec());

    WriteAheadLog<String, String> wal =
        new WriteAheadLog<>(path, serializer);

    return new WalKeyValueStore<>(
        new InMemoryKeyValueStore<>(),
        wal
    );
  }
}