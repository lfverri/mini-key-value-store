package br.com.lucasverri.shardinho.btree;

import br.com.lucasverri.shardinho.sharding.ConsistentHashShardRouter;
import br.com.lucasverri.shardinho.sharding.HashShardRouter;
import br.com.lucasverri.shardinho.sharding.ShardRouter;
import br.com.lucasverri.shardinho.sharding.ShardedKeyValueStore;
import br.com.lucasverri.shardinho.store.KeyValueStore;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.IntStream;

public final class BTreeAndShardingLab {

  private static final List<Integer> SAMPLE_KEYS =
      IntStream.range(0, 10_000).boxed().toList();

  private BTreeAndShardingLab() {
  }

  public static void main(String[] args) {
    demonstrateBTreeShape(2);
    demonstrateBTreeShape(3);
    demonstrateSequentialDeletion();
    compareShardDistribution();
    demonstrateBTreePerShard();
    demonstrateDataMigration();
  }

  private static void demonstrateBTreeShape(int minimumDegree) {
    System.out.printf(
        "%n=== B-tree: grau mínimo %d ===%n",
        minimumDegree
    );

    BTree<Integer, String> tree =
        new BTree<>(minimumDegree, Integer::compareTo);
    int[] insertionOrder = {10, 20, 5, 6, 12, 30, 7, 17};

    for (int key : insertionOrder) {
      tree.put(key, "value-" + key);
      System.out.println("Após inserir " + key + ":");
      printTreeLevels(tree);
    }

    for (int key : new int[]{6, 20, 10, 5}) {
      System.out.println("Removido " + key + ": "
          + tree.delete(key).orElse("não encontrado"));
      printTreeLevels(tree);
    }
  }

  private static void demonstrateSequentialDeletion() {
    System.out.println("\n=== Rebalanceamento ao excluir em ordem crescente ===");

    BTree<Integer, String> tree = new BTree<>(2, Integer::compareTo);

    for (int key = 1; key <= 40; key++) {
      tree.put(key, "value-" + key);
    }

    printTreeLevels(tree);

    for (int key = 1; key <= 40; key++) {
      tree.delete(key);

      if (key == 1 || key % 5 == 0) {
        System.out.println("Após excluir até " + key + ":");
        printTreeLevels(tree);
      }
    }
  }

  private static void printTreeLevels(BTree<Integer, String> tree) {
    List<List<List<Integer>>> levels = tree.levelsSnapshot();

    for (int level = 0; level < levels.size(); level++) {
      System.out.println("  nível " + level + ": " + levels.get(level));
    }
  }

  private static void compareShardDistribution() {
    List<String> threeShards = List.of("node-a", "node-b", "node-c");
    List<String> fourShards =
        List.of("node-a", "node-b", "node-c", "node-d");
    HashShardRouter<Integer> hash3 = new HashShardRouter<>(3);
    HashShardRouter<Integer> hash4 = new HashShardRouter<>(4);
    ConsistentHashShardRouter<Integer> consistent3 =
        new ConsistentHashShardRouter<>(threeShards, 64);
    ConsistentHashShardRouter<Integer> consistent4 =
        new ConsistentHashShardRouter<>(fourShards, 64);

    System.out.println("\n=== Distribuição de 10.000 chaves ===");
    System.out.println("Hash modular: "
        + distribution(SAMPLE_KEYS, hash3::shardFor, List.of(0, 1, 2)));
    System.out.println("Consistent hashing: "
        + distribution(SAMPLE_KEYS, consistent3::shardFor, threeShards));
    printMovement("Hash modular", hash3, hash4);
    printMovement("Consistent hashing", consistent3, consistent4);
  }

  private static <S> Map<S, Integer> distribution(
      List<Integer> keys,
      Function<Integer, S> route,
      List<S> shardIds
  ) {
    Map<S, Integer> counts = new LinkedHashMap<>();
    shardIds.forEach(shardId -> counts.put(shardId, 0));

    for (int key : keys) {
      S shardId = route.apply(key);
      counts.compute(shardId, (ignored, count) -> count + 1);
    }

    return counts;
  }

  private static <S, T> void printMovement(
      String label,
      ShardRouter<Integer, S> oldRouter,
      ShardRouter<Integer, T> newRouter
  ) {
    long moved = SAMPLE_KEYS.stream()
        .filter(key -> !oldRouter.shardFor(key).equals(newRouter.shardFor(key)))
        .count();
    double percentage = moved * 100.0 / SAMPLE_KEYS.size();

    System.out.printf(
        "%s ao adicionar um shard: %d/%d chaves remapeadas (%.1f%%)%n",
        label,
        moved,
        SAMPLE_KEYS.size(),
        percentage
    );
  }

  private static void demonstrateBTreePerShard() {
    List<String> shardIds =
        List.of("node-a", "node-b", "node-c", "node-d");
    ConsistentHashShardRouter<Integer> router =
        new ConsistentHashShardRouter<>(shardIds, 64);
    Map<String, KeyValueStore<Integer, String>> shards =
        createBTreeShards(shardIds);
    ShardedKeyValueStore<Integer, String, String> shardedStore =
        new ShardedKeyValueStore<>(shards, router);
    BTree<Integer, String> reference =
        new BTree<>(2, Integer::compareTo);

    for (int key = 0; key < 1_000; key++) {
      String value = "value-" + key;
      shardedStore.put(key, value);
      reference.put(key, value);
    }

    Map<String, Integer> shardSizes = new LinkedHashMap<>();
    shards.forEach((shardId, store) ->
        shardSizes.put(shardId, store.size()));

    System.out.println("\n=== B-tree em cada shard ===");
    System.out.println("Entradas por shard: " + shardSizes);
    System.out.println("Total no store particionado: "
        + shardedStore.size());
    System.out.println("Mesmo conteúdo que uma B-tree única: "
        + shardedStore.snapshot().equals(reference.snapshot()));
  }

  private static void demonstrateDataMigration() {
    List<String> oldShardIds =
        List.of("node-a", "node-b", "node-c");
    List<String> newShardIds =
        List.of("node-a", "node-b", "node-c", "node-d");
    ConsistentHashShardRouter<Integer> oldRouter =
        new ConsistentHashShardRouter<>(oldShardIds, 64);
    ConsistentHashShardRouter<Integer> newRouter =
        new ConsistentHashShardRouter<>(newShardIds, 64);
    Map<String, KeyValueStore<Integer, String>> oldShards =
        createBTreeShards(oldShardIds);
    ShardedKeyValueStore<Integer, String, String> oldStore =
        new ShardedKeyValueStore<>(oldShards, oldRouter);

    for (int key = 0; key < 1_000; key++) {
      oldStore.put(key, "value-" + key);
    }

    Map<String, KeyValueStore<Integer, String>> expandedShards =
        new LinkedHashMap<>(oldShards);
    expandedShards.put("node-d", new BTree<>(2, Integer::compareTo));
    ShardedKeyValueStore<Integer, String, String> expandedStore =
        new ShardedKeyValueStore<>(expandedShards, newRouter);
    long missingBeforeMigration = IntStream.range(0, 1_000)
        .filter(key -> expandedStore.get(key).isEmpty())
        .count();

    for (int key = 0; key < 1_000; key++) {
      String oldShard = oldRouter.shardFor(key);
      String newShard = newRouter.shardFor(key);

      if (!oldShard.equals(newShard)) {
        var value = oldShards.get(oldShard).delete(key);

        if (value.isPresent()) {
          expandedShards.get(newShard).put(key, value.get());
        }
      }
    }

    long missingAfterMigration = IntStream.range(0, 1_000)
        .filter(key -> expandedStore.get(key).isEmpty())
        .count();

    System.out.println("\n=== Mudança de roteador e migração ===");
    System.out.println("Chaves sem leitura após mudar apenas o roteador: "
        + missingBeforeMigration);
    System.out.println("Chaves sem leitura após copiar as remapeadas: "
        + missingAfterMigration);
    System.out.println("Entradas no store após a migração: "
        + expandedStore.size());
  }

  private static Map<String, KeyValueStore<Integer, String>> createBTreeShards(
      List<String> shardIds
  ) {
    Map<String, KeyValueStore<Integer, String>> shards = new LinkedHashMap<>();

    for (String shardId : shardIds) {
      shards.put(shardId, new BTree<>(2, Integer::compareTo));
    }

    return shards;
  }
}
