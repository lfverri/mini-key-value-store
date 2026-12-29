package br.com.lucasverri.shardinho.sharding;

import br.com.lucasverri.shardinho.exception.InvalidEntryException;


public class HashShardRouter<K> implements ShardRouter<K, Integer> {

  private final int shardCount;

  public HashShardRouter(int shardCount) {
    if (shardCount < 1) {
      throw new InvalidEntryException("Shard count must be greater than zero");
    }
    this.shardCount = shardCount;
  }

  @Override
  public Integer shardFor(K key) {
    if (key == null) {
      throw new InvalidEntryException("Key cannot be null");
    }

    return Math.floorMod(key.hashCode(), shardCount);
  }
}
