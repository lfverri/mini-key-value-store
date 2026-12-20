package br.com.lucasverri.shardinho.wal;

import br.com.lucasverri.shardinho.serialization.Utf8StringKeyValueCodec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WriteAheadLogTest {

  @TempDir
  Path tempDir;

  private Path walPath;
  private WalEntrySerializer<String, String> serializer;
  private WriteAheadLog<String, String> wal;

  @BeforeEach
  void setUp() {
    walPath = tempDir.resolve("shardinho.wal");
    serializer = new WalEntrySerializer<>(new Utf8StringKeyValueCodec());
    wal = new WriteAheadLog<>(walPath, serializer);
  }

  @Test
  void appendsAndReadsEntriesInOrder() {
    WalEntry<String, String> put = new WalEntry<>(
        WalEntry.Operation.PUT,
        "user:1",
        "Lucas"
    );
    WalEntry<String, String> delete = new WalEntry<>(
        WalEntry.Operation.DELETE,
        "user:2",
        null
    );

    wal.append(put);
    wal.append(delete);

    assertEquals(List.of(put, delete), wal.readAll());
  }

  @Test
  void returnsEmptyWhenWalFileDoesNotExist() {
    assertTrue(wal.readAll().isEmpty());
  }

  @Test
  void recoversFromIncompleteLastEntryAndCanAppendAfterward() throws IOException {
    WalEntry<String, String> completeEntry = new WalEntry<>(
        WalEntry.Operation.PUT,
        "user:1",
        "Lucas"
    );
    WalEntry<String, String> incompleteEntry = new WalEntry<>(
        WalEntry.Operation.PUT,
        "user:2",
        "Ana"
    );
    WalEntry<String, String> appendedAfterRecovery = new WalEntry<>(
        WalEntry.Operation.PUT,
        "user:3",
        "Marina"
    );

    wal.append(completeEntry);
    wal.append(incompleteEntry);

    byte[] contents = Files.readAllBytes(walPath);
    byte[] truncatedContents = Arrays.copyOf(contents, contents.length - 2);
    Files.write(walPath, truncatedContents);

    assertEquals(List.of(completeEntry), wal.readAll());

    wal.append(appendedAfterRecovery);

    assertEquals(
        List.of(completeEntry, appendedAfterRecovery),
        wal.readAll()
    );
  }
}