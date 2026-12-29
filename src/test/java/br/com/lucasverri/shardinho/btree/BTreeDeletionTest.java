package br.com.lucasverri.shardinho.btree;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BTreeDeletionTest {

  private BTree<Integer, String> tree;

  @BeforeEach
  void setUp() {
    tree = new BTree<>(2, Comparator.naturalOrder());
  }

  @Test
  void deleteReturnsRemovedValueAndUpdatesSize() {
    tree.put(10, "ten");
    tree.put(20, "twenty");

    assertEquals(Optional.of("ten"), tree.delete(10));
    assertTrue(tree.get(10).isEmpty());
    assertEquals(1, tree.size());
  }

  @Test
  void deletingMissingKeyLeavesTreeUnchanged() {
    tree.put(10, "ten");

    assertTrue(tree.delete(99).isEmpty());
    assertEquals(Optional.of("ten"), tree.get(10));
    assertEquals(1, tree.size());
  }

  @Test
  void deletingAscendingKeysKeepsTreeUsableAfterItBecomesEmpty() {
    for (int key = 1; key <= 40; key++) {
      tree.put(key, "value-" + key);
    }

    for (int key = 1; key <= 40; key++) {
      assertEquals(Optional.of("value-" + key), tree.delete(key));
      assertEquals(40 - key, tree.size());
    }

    assertTrue(tree.get(1).isEmpty());

    tree.put(100, "after-empty");

    assertEquals(Optional.of("after-empty"), tree.get(100));
    assertEquals(1, tree.size());
  }

  @Test
  void deletingDescendingKeysKeepsRemainingEntriesSearchable() {
    for (int key = 1; key <= 40; key++) {
      tree.put(key, "value-" + key);
    }

    for (int key = 40; key >= 1; key--) {
      assertEquals(Optional.of("value-" + key), tree.delete(key));
      assertEquals(key - 1, tree.size());
    }
  }
}