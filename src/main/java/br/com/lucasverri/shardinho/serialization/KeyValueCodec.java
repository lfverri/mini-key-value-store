package br.com.lucasverri.shardinho.serialization;

public interface KeyValueCodec<K, V> {

  byte[] encodeKey(K key);

  K decodeKey(byte[] encodedKey);

  byte[] encodeValue(V value);

  V decodeValue(byte[] encodedValue);

}
