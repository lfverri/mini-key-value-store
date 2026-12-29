package br.com.lucasverri.shardinho.sharding;

public interface ShardRouter<K, S> {
  S shardFor(K key);
}
