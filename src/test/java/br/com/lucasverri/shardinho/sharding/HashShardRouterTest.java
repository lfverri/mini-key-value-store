package br.com.lucasverri.shardinho.sharding;

import br.com.lucasverri.shardinho.exception.InvalidEntryException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HashShardRouterTest {

  @Test
  void routesKeysToValidShardIndexes() {
    HashShardRouter<Integer> router = new HashShardRouter<>(4);

    for (int key = -20; key <= 20; key++) {
      int shardIndex = router.shardFor(key);

      assertTrue(shardIndex >= 0);
      assertTrue(shardIndex < 4);
    }
  }

  @Test
  void groupsKeysByShardUsingStreamCollector() {
    HashShardRouter<Integer> router = new HashShardRouter<>(4);
    List<Integer> keys = IntStream.range(0, 100)
        .boxed()
        .toList();

    Map<Integer, List<Integer>> keysByShard = keys.stream()
        .collect(Collectors.groupingBy(router::shardFor));

    assertEquals(4, keysByShard.size());
    assertEquals(25, keysByShard.get(0).size());
    assertEquals(25, keysByShard.get(1).size());
    assertEquals(25, keysByShard.get(2).size());
    assertEquals(25, keysByShard.get(3).size());
  }

  @Test
  void handlesNegativeHashCodes() {
    HashShardRouter<Integer> router = new HashShardRouter<>(5);

    int shardIndex = router.shardFor(Integer.MIN_VALUE);

    assertEquals(2, shardIndex);
  }

  @Test
  void rejectsInvalidShardCountAndNullKey() {
    HashShardRouter<Integer> router = new HashShardRouter<>(4);

    assertThrows(
        InvalidEntryException.class,
        () -> new HashShardRouter<Integer>(0)
    );
    assertThrows(
        InvalidEntryException.class,
        () -> router.shardFor(null)
    );
  }
}