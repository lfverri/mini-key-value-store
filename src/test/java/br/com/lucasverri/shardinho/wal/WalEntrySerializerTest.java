package br.com.lucasverri.shardinho.wal;

import br.com.lucasverri.shardinho.serialization.Utf8StringKeyValueCodec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.EOFException;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WalEntrySerializerTest {

  private WalEntrySerializer<String, String> serializer;

  @BeforeEach
  void setUp() {
    serializer = new WalEntrySerializer<>(new Utf8StringKeyValueCodec());
  }

  @Test
  void serializesAndDeserializesPutEntry() throws IOException {
    WalEntry<String, String> original = new WalEntry<>(
        WalEntry.Operation.PUT,
        "usuário:ação",
        "Lucas"
    );

    byte[] serialized = serializer.serialize(original);
    WalEntry<String, String> restored = serializer.deserialize(serialized);

    assertEquals(original, restored);
  }

  @Test
  void serializesAndDeserializesDeleteEntry() throws IOException {
    WalEntry<String, String> original = new WalEntry<>(
        WalEntry.Operation.DELETE,
        "user:1",
        null
    );

    byte[] serialized = serializer.serialize(original);
    WalEntry<String, String> restored = serializer.deserialize(serialized);

    assertEquals(original, restored);
  }

  @Test
  void rejectsIncompleteEntry() {
    assertThrows(
        EOFException.class,
        () -> serializer.deserialize(new byte[0])
    );
  }
}