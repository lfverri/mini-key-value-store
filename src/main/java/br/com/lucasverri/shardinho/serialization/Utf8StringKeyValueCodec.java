package br.com.lucasverri.shardinho.serialization;

import java.nio.charset.StandardCharsets;

public class Utf8StringKeyValueCodec
    implements KeyValueCodec<String, String> {

  @Override
  public byte[] encodeKey(String key) {
    return key.getBytes(StandardCharsets.UTF_8);
  }

  @Override
  public String decodeKey(byte[] encodedKey) {
    return new String(encodedKey, StandardCharsets.UTF_8);
  }

  @Override
  public byte[] encodeValue(String value) {
    return value.getBytes(StandardCharsets.UTF_8);
  }

  @Override
  public String decodeValue(byte[] encodedValue) {
    return new String(encodedValue, StandardCharsets.UTF_8);
  }

}
