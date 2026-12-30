package br.com.lucasverri.shardinho;

import br.com.lucasverri.shardinho.serialization.KeyValueCodec;
import br.com.lucasverri.shardinho.serialization.Utf8StringKeyValueCodec;
import br.com.lucasverri.shardinho.store.InMemoryKeyValueStore;
import br.com.lucasverri.shardinho.store.KeyValueStore;
import br.com.lucasverri.shardinho.store.WalKeyValueStore;
import br.com.lucasverri.shardinho.wal.WalEntrySerializer;
import br.com.lucasverri.shardinho.wal.WriteAheadLog;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.Scanner;

public class ShardinhoCli {

  public static void main(String[] args) {
    KeyValueStore<String, String> store = createStore();

    try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
      System.out.println("Shardinho — digite help para ver os comandos.");

      while (true) {
        System.out.print("> ");

        if (!scanner.hasNextLine()) {
          break;
        }

        String line = scanner
            .nextLine()
            .trim();

        if (line.isEmpty()) {
          continue;
        }

        String[] parts = line.split("\\s+", 3);
        String command = parts[0].toLowerCase();

        switch (command) {
          case "put" -> {
            if (parts.length < 3) {
              System.out.println("Uso: put <chave> <valor>");
              continue;
            }

            store.put(parts[1], parts[2]);
            System.out.println("Salvo.");
          }
          case "get" -> {
            if (parts.length < 2) {
              System.out.println("Uso: get <chave>");
              continue;
            }

            System.out.println(
                store
                    .get(parts[1])
                    .orElse("Chave não encontrada.")
            );
          }
          case "delete" -> {
            if (parts.length < 2) {
              System.out.println("Uso: delete <chave>");
              continue;
            }

            store
                .delete(parts[1])
                .ifPresentOrElse(
                    value -> System.out.println("Removido: " + value),
                    () -> System.out.println("Chave não encontrada.")
                );
          }
          case "size" -> System.out.println(store.size());
          case "help" -> printHelp();
          case "show" -> showEntries(store);
          case "exit", "quit" -> {
            System.out.println("Encerrando.");
            return;

          }
          default -> System.out.println(
              "Comando desconhecido. Digite help."
          );
        }
      }
    }
  }

  private static void showEntries(KeyValueStore<String, String> store) {
    Map<String, String> entries = store.snapshot();

    System.out.printf("%-24s | %s%n", "chave", "valor");
    System.out.println("-------------------------+--------------------");

    entries
        .entrySet()
        .stream()
        .sorted(Map.Entry.comparingByKey())
        .forEach(entry -> System.out.printf(
            "%-24s | %s%n",
            entry.getKey(),
            entry.getValue()
        ));
  }

  private static KeyValueStore<String, String> createStore() {
    KeyValueCodec<String, String> codec =
        new Utf8StringKeyValueCodec();

    WalEntrySerializer<String, String> serializer =
        new WalEntrySerializer<>(codec);

    WriteAheadLog<String, String> wal =
        new WriteAheadLog<>(
            Path.of("data", "shardinho.wal"),
            serializer
        );

    return new WalKeyValueStore<>(
        new InMemoryKeyValueStore<>(),
        wal
    );
  }

  private static void printHelp() {
    System.out.println("put <chave> <valor>  - salva um valor");
    System.out.println("get <chave>          - consulta um valor");
    System.out.println("delete <chave>       - remove um valor");
    System.out.println("size                 - mostra a quantidade de entradas");
    System.out.println("show                 - mostra todas as entradas");
    System.out.println("exit                 - encerra o programa");
  }
}