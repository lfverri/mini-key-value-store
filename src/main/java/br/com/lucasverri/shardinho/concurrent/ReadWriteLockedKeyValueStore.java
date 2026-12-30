package br.com.lucasverri.shardinho.concurrent;

import br.com.lucasverri.shardinho.exception.InvalidEntryException;
import br.com.lucasverri.shardinho.store.KeyValueStore;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class ReadWriteLockedKeyValueStore<K, V>
    implements KeyValueStore<K, V> {

  private final KeyValueStore<K, V> delegate;
  private final ReentrantReadWriteLock lock =
      new ReentrantReadWriteLock();

  public ReadWriteLockedKeyValueStore(KeyValueStore<K, V> delegate) {
    if (delegate == null) {
      throw new InvalidEntryException("Delegate store cannot be null");
    }

    this.delegate = delegate;
  }

  @Override
  public Optional<V> get(K key) {
    lock
        .readLock()
        .lock();

    try {
      return delegate.get(key);
    } finally {
      lock
          .readLock()
          .unlock();
    }
  }

  @Override
  public void put(K key, V value) {
    lock
        .writeLock()
        .lock();

    try {
      delegate.put(key, value);
    } finally {
      lock
          .writeLock()
          .unlock();
    }
  }

  @Override
  public Optional<V> delete(K key) {
    lock
        .writeLock()
        .lock();

    try {
      return delegate.delete(key);
    } finally {
      lock
          .writeLock()
          .unlock();
    }
  }

  @Override
  public boolean containsKey(K key) {
    lock
        .readLock()
        .lock();

    try {
      return delegate.containsKey(key);
    } finally {
      lock
          .readLock()
          .unlock();
    }
  }

  @Override
  public int size() {
    lock
        .readLock()
        .lock();

    try {
      return delegate.size();
    } finally {
      lock
          .readLock()
          .unlock();
    }
  }

  @Override
  public Map<K, V> snapshot() {
    lock
        .readLock()
        .lock();

    try {
      return delegate.snapshot();
    } finally {
      lock
          .readLock()
          .unlock();
    }
  }
}