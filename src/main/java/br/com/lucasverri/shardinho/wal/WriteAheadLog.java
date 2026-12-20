package br.com.lucasverri.shardinho.wal;

import br.com.lucasverri.shardinho.exception.InvalidEntryException;
import br.com.lucasverri.shardinho.exception.StorageException;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

public class WriteAheadLog<K, V> {

  private final Path path;
  private final WalEntrySerializer<K, V> serializer;

  public WriteAheadLog(
      Path path,
      WalEntrySerializer<K, V> serializer
  ) {
    if (path == null) {
      throw new InvalidEntryException("WAL path cannot be null");
    }

    if (serializer == null) {
      throw new InvalidEntryException("WAL serializer cannot be null");
    }

    this.path = path.toAbsolutePath().normalize();
    this.serializer = serializer;

    try {
      Path parent = this.path.getParent();

      if (parent != null) {
        Files.createDirectories(parent);
      }
    } catch (IOException exception) {
      throw new StorageException("Could not create WAL directory", exception);
    }
  }

  public void append(WalEntry<K, V> entry) {
    try {
      byte[] payload = serializer.serialize(entry);

      ByteBuffer record = ByteBuffer.allocate(Integer.BYTES + payload.length);
      record.putInt(payload.length);
      record.put(payload);
      record.flip();

      try (FileChannel channel = FileChannel.open(
          path,
          StandardOpenOption.CREATE,
          StandardOpenOption.WRITE,
          StandardOpenOption.APPEND
      )) {
        while (record.hasRemaining()) {
          channel.write(record);
        }

        channel.force(true);
      }
    } catch (IOException exception) {
      throw new StorageException("Could not append to WAL file: " + path, exception);
    }
  }

  public List<WalEntry<K, V>> readAll() {
    if (Files.notExists(path)) {
      return List.of();
    }

    List<WalEntry<K, V>> entries = new ArrayList<>();

    try (FileChannel channel = FileChannel.open(
        path,
        StandardOpenOption.READ,
        StandardOpenOption.WRITE
    )) {
      ByteBuffer lengthBuffer = ByteBuffer.allocate(Integer.BYTES);

      while (channel.position() < channel.size()) {
        long recordStart = channel.position();
        lengthBuffer.clear();

        if (!readFully(channel, lengthBuffer)) {
          channel.truncate(recordStart);
          channel.force(true);
          break;
        }

        lengthBuffer.flip();
        int recordLength = lengthBuffer.getInt();

        if (recordLength < 0) {
          throw new IOException("Negative WAL record length at byte " + recordStart);
        }

        if (recordLength > channel.size() - channel.position()) {
          channel.truncate(recordStart);
          channel.force(true);
          break;
        }

        ByteBuffer payload = ByteBuffer.allocate(recordLength);

        if (!readFully(channel, payload)) {
          channel.truncate(recordStart);
          channel.force(true);
          break;
        }

        entries.add(serializer.deserialize(payload.array()));
      }

      return List.copyOf(entries);
    } catch (IOException exception) {
      throw new StorageException("Could not read WAL file: " + path, exception);
    }
  }

  private static boolean readFully(FileChannel channel, ByteBuffer buffer)
      throws IOException {
    while (buffer.hasRemaining()) {
      int bytesRead = channel.read(buffer);

      if (bytesRead == -1) {
        return false;
      }
    }

    return true;
  }
}