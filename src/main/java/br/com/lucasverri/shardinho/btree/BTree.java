package br.com.lucasverri.shardinho.btree;

import br.com.lucasverri.shardinho.exception.InvalidEntryException;
import br.com.lucasverri.shardinho.store.KeyValueStore;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class BTree<K, V> implements KeyValueStore<K, V> {

  private final int minimumDegree;
  private final Comparator<? super K> comparator;
  private Node<K, V> root;
  private int size;

  public BTree(
      int minimumDegree,
      Comparator<? super K> comparator
  ) {
    if (minimumDegree < 2) {
      throw new InvalidEntryException(
          "Minimum degree must be at least 2"
      );
    }

    if (comparator == null) {
      throw new InvalidEntryException("Comparator cannot be null");
    }

    this.minimumDegree = minimumDegree;
    this.comparator = comparator;
    this.root = new Node<>(true);
  }

  @Override
  public Optional<V> get(K key) {
    validateKey(key);
    return search(root, key);
  }

  @Override
  public boolean containsKey(K key) {
    validateKey(key);
    return search(root, key).isPresent();
  }

  @Override
  public int size() {
    return size;
  }

  @Override

  public Map<K, V> snapshot() {
    Map<K, V> entries = new LinkedHashMap<>();
    collectEntriesInOrder(root, entries);
    return Collections.unmodifiableMap(entries);
  }

  List<List<List<K>>> levelsSnapshot() {
    List<List<List<K>>> levels = new ArrayList<>();
    Deque<Node<K, V>> currentLevel = new ArrayDeque<>();
    currentLevel.add(root);

    while (!currentLevel.isEmpty()) {
      List<List<K>> levelKeys = new ArrayList<>();
      Deque<Node<K, V>> nextLevel = new ArrayDeque<>();

      while (!currentLevel.isEmpty()) {
        Node<K, V> node = currentLevel.remove();
        levelKeys.add(List.copyOf(node.keys));

        if (!node.leaf) {
          nextLevel.addAll(node.children);
        }
      }

      levels.add(List.copyOf(levelKeys));
      currentLevel = nextLevel;
    }

    return List.copyOf(levels);
  }

  @Override
  public void put(K key, V value) {
    validateKey(key);
    validateValue(value);

    if (updateExistingValue(root, key, value)) {
      return;
    }

    if (root.keys.size() == maxKeys()) {
      Node<K, V> newRoot = new Node<>(false);
      newRoot.children.add(root);
      splitChild(newRoot, 0);
      root = newRoot;
    }

    insertNonFull(root, key, value);
    size++;
  }

  @Override
  public Optional<V> delete(K key) {
    validateKey(key);

    Optional<V> existingValue = search(root, key);

    if (existingValue.isEmpty()) {
      return Optional.empty();
    }

    deleteFromNode(root, key);

    if (root.keys.isEmpty() && !root.leaf) {
      root = root.children.get(0);
    }

    size--;
    return existingValue;
  }

  private Optional<V> search(Node<K, V> node, K key) {
    int index = findKeyIndex(node, key);

    if (index < node.keys.size()
        && comparator.compare(key, node.keys.get(index)) == 0) {
      return Optional.of(node.values.get(index));
    }

    if (node.leaf) {
      return Optional.empty();
    }

    return search(node.children.get(index), key);
  }

  private boolean updateExistingValue(
      Node<K, V> node,
      K key,
      V value
  ) {
    int index = findKeyIndex(node, key);

    if (index < node.keys.size()
        && comparator.compare(key, node.keys.get(index)) == 0) {
      node.values.set(index, value);
      return true;
    }

    if (node.leaf) {
      return false;
    }

    return updateExistingValue(node.children.get(index), key, value);
  }

  private void insertNonFull(
      Node<K, V> node,
      K key,
      V value
  ) {
    int index = node.keys.size() - 1;

    if (node.leaf) {
      while (index >= 0
          && comparator.compare(key, node.keys.get(index)) < 0) {
        index--;
      }

      node.keys.add(index + 1, key);
      node.values.add(index + 1, value);
      return;
    }

    while (index >= 0
        && comparator.compare(key, node.keys.get(index)) < 0) {
      index--;
    }

    index++;

    if (node.children.get(index).keys.size() == maxKeys()) {
      splitChild(node, index);

      if (comparator.compare(key, node.keys.get(index)) > 0) {
        index++;
      }
    }

    insertNonFull(node.children.get(index), key, value);
  }

  private void splitChild(Node<K, V> parent, int childIndex) {
    Node<K, V> fullChild = parent.children.get(childIndex);
    Node<K, V> sibling = new Node<>(fullChild.leaf);
    int medianIndex = minimumDegree - 1;

    K medianKey = fullChild.keys.get(medianIndex);
    V medianValue = fullChild.values.get(medianIndex);

    for (int index = minimumDegree;
         index < fullChild.keys.size();
         index++) {
      sibling.keys.add(fullChild.keys.get(index));
      sibling.values.add(fullChild.values.get(index));
    }

    if (!fullChild.leaf) {
      for (int index = minimumDegree;
           index < fullChild.children.size();
           index++) {
        sibling.children.add(fullChild.children.get(index));
      }
    }

    while (fullChild.keys.size() > medianIndex) {
      int lastIndex = fullChild.keys.size() - 1;
      fullChild.keys.remove(lastIndex);
      fullChild.values.remove(lastIndex);
    }

    while (fullChild.children.size() > minimumDegree) {
      int lastIndex = fullChild.children.size() - 1;
      fullChild.children.remove(lastIndex);
    }

    parent.keys.add(childIndex, medianKey);
    parent.values.add(childIndex, medianValue);
    parent.children.add(childIndex + 1, sibling);
  }

  private void deleteFromNode(Node<K, V> node, K key) {
    int index = findKeyIndex(node, key);

    if (index < node.keys.size()
        && comparator.compare(key, node.keys.get(index)) == 0) {
      if (node.leaf) {
        node.keys.remove(index);
        node.values.remove(index);
      } else {
        deleteFromInternalNode(node, index);
      }
      return;
    }

    if (node.leaf) {
      return;
    }

    boolean wasLastChild = index == node.keys.size();

    if (node.children.get(index).keys.size() < minimumDegree) {
      fillChild(node, index);
    }

    if (wasLastChild && index > node.keys.size()) {
      deleteFromNode(node.children.get(index - 1), key);
    } else {
      deleteFromNode(node.children.get(index), key);
    }
  }

  private void deleteFromInternalNode(Node<K, V> node, int index) {
    K keyToDelete = node.keys.get(index);
    Node<K, V> leftChild = node.children.get(index);
    Node<K, V> rightChild = node.children.get(index + 1);

    if (leftChild.keys.size() >= minimumDegree) {
      Entry<K, V> predecessor = maximumEntry(leftChild);
      node.keys.set(index, predecessor.key());
      node.values.set(index, predecessor.value());
      deleteFromNode(leftChild, predecessor.key());
    } else if (rightChild.keys.size() >= minimumDegree) {
      Entry<K, V> successor = minimumEntry(rightChild);
      node.keys.set(index, successor.key());
      node.values.set(index, successor.value());
      deleteFromNode(rightChild, successor.key());
    } else {
      mergeChildren(node, index);
      deleteFromNode(leftChild, keyToDelete);
    }
  }

  private void fillChild(Node<K, V> parent, int childIndex) {
    if (childIndex > 0
        && parent.children.get(childIndex - 1).keys.size() >= minimumDegree) {
      borrowFromPreviousSibling(parent, childIndex);
    } else if (childIndex < parent.keys.size()
        && parent.children.get(childIndex + 1).keys.size() >= minimumDegree) {
      borrowFromNextSibling(parent, childIndex);
    } else if (childIndex < parent.keys.size()) {
      mergeChildren(parent, childIndex);
    } else {
      mergeChildren(parent, childIndex - 1);
    }
  }

  private void borrowFromPreviousSibling(
      Node<K, V> parent,
      int childIndex
  ) {
    Node<K, V> child = parent.children.get(childIndex);
    Node<K, V> sibling = parent.children.get(childIndex - 1);

    child.keys.add(0, parent.keys.get(childIndex - 1));
    child.values.add(0, parent.values.get(childIndex - 1));

    if (!child.leaf) {
      int lastChildIndex = sibling.children.size() - 1;
      child.children.add(0, sibling.children.remove(lastChildIndex));
    }

    int lastKeyIndex = sibling.keys.size() - 1;
    parent.keys.set(childIndex - 1, sibling.keys.remove(lastKeyIndex));
    parent.values.set(childIndex - 1, sibling.values.remove(lastKeyIndex));
  }

  private void borrowFromNextSibling(
      Node<K, V> parent,
      int childIndex
  ) {
    Node<K, V> child = parent.children.get(childIndex);
    Node<K, V> sibling = parent.children.get(childIndex + 1);

    child.keys.add(parent.keys.get(childIndex));
    child.values.add(parent.values.get(childIndex));

    if (!child.leaf) {
      child.children.add(sibling.children.remove(0));
    }

    parent.keys.set(childIndex, sibling.keys.remove(0));
    parent.values.set(childIndex, sibling.values.remove(0));
  }

  private void mergeChildren(Node<K, V> parent, int leftChildIndex) {
    Node<K, V> leftChild = parent.children.get(leftChildIndex);
    Node<K, V> rightChild = parent.children.get(leftChildIndex + 1);

    leftChild.keys.add(parent.keys.remove(leftChildIndex));
    leftChild.values.add(parent.values.remove(leftChildIndex));

    leftChild.keys.addAll(rightChild.keys);
    leftChild.values.addAll(rightChild.values);
    leftChild.children.addAll(rightChild.children);

    parent.children.remove(leftChildIndex + 1);
  }

  private Entry<K, V> maximumEntry(Node<K, V> node) {
    while (!node.leaf) {
      node = node.children.get(node.children.size() - 1);
    }

    int lastIndex = node.keys.size() - 1;
    return new Entry<>(node.keys.get(lastIndex), node.values.get(lastIndex));
  }

  private Entry<K, V> minimumEntry(Node<K, V> node) {
    while (!node.leaf) {
      node = node.children.get(0);
    }

    return new Entry<>(node.keys.get(0), node.values.get(0));
  }

  private void collectEntriesInOrder(
      Node<K, V> node,
      Map<K, V> destination
  ) {
    for (int index = 0; index < node.keys.size(); index++) {
      if (!node.leaf) {
        collectEntriesInOrder(node.children.get(index), destination);
      }

      destination.put(node.keys.get(index), node.values.get(index));
    }

    if (!node.leaf) {
      collectEntriesInOrder(
          node.children.get(node.children.size() - 1),
          destination
      );
    }
  }

  private int findKeyIndex(Node<K, V> node, K key) {
    int index = 0;

    while (index < node.keys.size()
        && comparator.compare(key, node.keys.get(index)) > 0) {
      index++;
    }

    return index;
  }

  private int maxKeys() {
    return 2 * minimumDegree - 1;
  }

  private void validateKey(K key) {
    if (key == null) {
      throw new InvalidEntryException("Key cannot be null");
    }
  }

  private void validateValue(V value) {
    if (value == null) {
      throw new InvalidEntryException("Value cannot be null");
    }
  }

  private record Entry<K, V>(K key, V value) {
  }

  private static class Node<K, V> {

    private final List<K> keys = new ArrayList<>();
    private final List<V> values = new ArrayList<>();
    private final List<Node<K, V>> children = new ArrayList<>();
    private final boolean leaf;

    private Node(boolean leaf) {
      this.leaf = leaf;
    }
  }
}