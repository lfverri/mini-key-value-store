package br.com.lucasverri.shardinho.sharding;

import br.com.lucasverri.shardinho.exception.InvalidEntryException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsistentHashShardRouterTest {

  @Test
  void routesDeterministicallyToConfiguredShardIds() {
    Set<String> shardIds = Set.of("node-a", "node-b", "node-c");
    ConsistentHashShardRouter<Integer> router =
        new ConsistentHashShardRouter<>(shardIds, 32);

    for (int key = 0; key < 1_000; key++) {
      String firstRoute = router.shardFor(key);
      String secondRoute = router.shardFor(key);

      assertTrue(shardIds.contains(firstRoute));
      assertEquals(firstRoute, secondRoute);
    }
  }

  @Test
  void addingShardPreservesMostExistingRoutes() {
    ConsistentHashShardRouter<Integer> originalRouter =
        new ConsistentHashShardRouter<>(
            Set.of("node-a", "node-b", "node-c"),
            64
        );

    ConsistentHashShardRouter<Integer> expandedRouter =
        new ConsistentHashShardRouter<>(
            Set.of("node-a", "node-b", "node-c", "node-d"),
            64
        );

    List<Integer> keys = IntStream.range(0, 5_000)
        .boxed()
        .toList();

    long movedKeys = keys.stream()
        .filter(key -> !originalRouter.shardFor(key)
            .equals(expandedRouter.shardFor(key)))
        .count();

    assertTrue(movedKeys > 0);
    assertTrue(
        movedKeys < keys.size() / 2,
        "Adding one shard should preserve most existing routes"
    );
  }

  @Test
  void routesEveryKeyToTheOnlyConfiguredShard() {
    ConsistentHashShardRouter<Integer> router =
        new ConsistentHashShardRouter<>(Set.of("only-node"), 8);

    assertEquals("only-node", router.shardFor(1));
    assertEquals("only-node", router.shardFor(999));
  }

  @Test
  void rejectsInvalidShardConfiguration() {
    assertThrows(
        InvalidEntryException.class,
        () -> new ConsistentHashShardRouter<Integer>(Set.of(), 8)
    );
    assertThrows(
        InvalidEntryException.class,
        () -> new ConsistentHashShardRouter<>(
            Set.of("node-a"),
            0
        )
    );
    assertThrows(
        InvalidEntryException.class,
        () -> new ConsistentHashShardRouter<>(
            List.of("node-a", "node-a"),
            8
        )
    );
  }
}