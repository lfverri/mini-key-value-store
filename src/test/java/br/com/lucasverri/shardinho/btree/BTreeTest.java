package br.com.lucasverri.shardinho.btree;

import br.com.lucasverri.shardinho.exception.InvalidEntryException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BTreeTest {

  private BTree<Integer, String> tree;

  @BeforeEach
  void setUp() {
    tree = new BTree<>(2, Comparator.naturalOrder());
  }

  @Test
  void returnsEmptyWhenKeyDoesNotExist() {
    assertTrue(tree.get(10).isEmpty());
    assertEquals(0, tree.size());
  }

  @Test
  void splitsNodesAndKeepsInsertedEntriesSearchable() {
    for (int key = 1; key <= 40; key++) {
      tree.put(key, "value-" + key);
    }

    assertEquals(40, tree.size());

    for (int key = 1; key <= 40; key++) {
      assertEquals(Optional.of("value-" + key), tree.get(key));
    }
  }

  @Test
  void updatesExistingKeyWithoutIncreasingSize() {
    tree.put(7, "old value");
    tree.put(7, "new value");

    assertEquals(Optional.of("new value"), tree.get(7));
    assertEquals(1, tree.size());
  }

  @Test
  void usesProvidedComparator() {
    BTree<Integer, String> reverseTree =
        new BTree<>(2, Comparator.reverseOrder());

    for (int key = 1; key <= 20; key++) {
      reverseTree.put(key, "value-" + key);
    }

    for (int key = 1; key <= 20; key++) {
      assertEquals(
          Optional.of("value-" + key),
          reverseTree.get(key)
      );
    }
  }

  @Test
  void rejectsInvalidConfigurationAndNullEntries() {
    assertAll(
        () -> assertThrows(
            InvalidEntryException.class,
            () -> new BTree<Integer, String>(
                1,
                Comparator.naturalOrder()
            )
        ),
        () -> assertThrows(
            InvalidEntryException.class,
            () -> new BTree<Integer, String>(2, null)
        ),
        () -> assertThrows(
            InvalidEntryException.class,
            () -> tree.get(null)
        ),
        () -> assertThrows(
            InvalidEntryException.class,
            () -> tree.put(1, null)
        )
    );
  }
}