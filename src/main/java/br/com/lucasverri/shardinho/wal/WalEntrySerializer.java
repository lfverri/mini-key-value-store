package br.com.lucasverri.shardinho.wal;

import br.com.lucasverri.shardinho.exception.InvalidEntryException;
import br.com.lucasverri.shardinho.serialization.KeyValueCodec;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;

public class WalEntrySerializer<K, V> {

  private static final int PUT_OPERATION_CODE = 1;
  private static final int DELETE_OPERATION_CODE = 2;

  private final KeyValueCodec<K, V> codec;

  public WalEntrySerializer(KeyValueCodec<K, V> codec) {
    if (codec == null) {
      throw new InvalidEntryException("Codec cannot be null");
    }

    this.codec = codec;
  }

  public byte[] serialize(WalEntry<K, V> entry) throws IOException {
    if (entry == null) {
      throw new InvalidEntryException("WAL entry cannot be null");
    }

    ByteArrayOutputStream bytes = new ByteArrayOutputStream();

    try (DataOutputStream output = new DataOutputStream(bytes)) {
      int operationCode = switch (entry.operation()) {
        case PUT -> PUT_OPERATION_CODE;
        case DELETE -> DELETE_OPERATION_CODE;
      };

      output.writeByte(operationCode);
      writeBytes(output, codec.encodeKey(entry.key()));

      if (entry.operation() == WalEntry.Operation.PUT) {
        writeBytes(output, codec.encodeValue(entry.value()));
      }
    }

    return bytes.toByteArray();
  }

  public WalEntry<K, V> deserialize(byte[] serializedEntry) throws IOException {
    if (serializedEntry == null) {
      throw new InvalidEntryException("Serialized entry cannot be null");
    }

    try (DataInputStream input = new DataInputStream(
        new ByteArrayInputStream(serializedEntry))) {

      int operationCode = input.readUnsignedByte();
      K key = codec.decodeKey(readBytes(input));

      WalEntry<K, V> entry;

      if (operationCode == PUT_OPERATION_CODE) {
        V value = codec.decodeValue(readBytes(input));
        entry = new WalEntry<>(WalEntry.Operation.PUT, key, value);
      } else if (operationCode == DELETE_OPERATION_CODE) {
        entry = new WalEntry<>(WalEntry.Operation.DELETE, key, null);
      } else {
        throw new IOException("Unknown WAL operation code: " + operationCode);
      }

      if (input.available() > 0) {
        throw new IOException("Unexpected trailing bytes in WAL entry");
      }

      return entry;
    }
  }

  private static void writeBytes(
      DataOutputStream output,
      byte[] bytes
  ) throws IOException {
    if (bytes == null) {
      throw new InvalidEntryException("Encoded data cannot be null");
    }

    output.writeInt(bytes.length);
    output.write(bytes);
  }

  private static byte[] readBytes(DataInputStream input) throws IOException {
    int length = input.readInt();

    if (length < 0 || length > input.available()) {
      throw new EOFException("Invalid or incomplete data in WAL entry");
    }

    return input.readNBytes(length);
  }
}