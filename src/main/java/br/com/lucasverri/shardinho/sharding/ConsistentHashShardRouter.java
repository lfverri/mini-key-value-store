package br.com.lucasverri.shardinho.sharding;

import br.com.lucasverri.shardinho.exception.InvalidEntryException;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;

public class ConsistentHashShardRouter<K>
    implements ShardRouter<K, String> {

  private final NavigableMap<Long, String> ring = new TreeMap<>();

  public ConsistentHashShardRouter(
      Collection<String> shardIds,
      int virtualNodesPerShard
  ) {
    if (shardIds == null || shardIds.isEmpty()) {
      throw new InvalidEntryException("At least one shard is required");
    }

    if (virtualNodesPerShard < 1) {
      throw new InvalidEntryException(
          "Virtual node count must be greater than zero"
      );
    }

    Set<String> uniqueShardIds = new HashSet<>();

    for (String shardId : shardIds) {
      if (shardId == null || shardId.isBlank()) {
        throw new InvalidEntryException(
            "Shard IDs cannot be null or blank"
        );
      }

      if (!uniqueShardIds.add(shardId)) {
        throw new InvalidEntryException(
            "Shard IDs must be unique: " + shardId
        );
      }
    }

    for (String shardId : uniqueShardIds) {
      for (int virtualNode = 0;
           virtualNode < virtualNodesPerShard;
           virtualNode++) {
        String token = shardId + "#" + virtualNode;
        long position = hash(token);

        if (ring.putIfAbsent(position, shardId) != null) {
          throw new InvalidEntryException(
              "Hash collision while building ring"
          );
        }
      }
    }
  }

  @Override
  public String shardFor(K key) {
    if (key == null) {
      throw new InvalidEntryException("Key cannot be null");
    }

    long position = hash(Integer.toString(key.hashCode()));
    Map.Entry<Long, String> entry = ring.ceilingEntry(position);

    if (entry == null) {
      return ring.firstEntry().getValue();
    }

    return entry.getValue();
  }

  private static long hash(String value) {
    long hash = 0xcbf29ce484222325L;

    for (byte character : value.getBytes(StandardCharsets.UTF_8)) {
      hash ^= character & 0xff;
      hash *= 0x100000001b3L;
    }

    return hash;
  }
}