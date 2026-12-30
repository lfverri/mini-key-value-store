# Shardinho

Shardinho é um projeto experimental de armazenamento chave-valor, escrito em Java puro. Ele reúne implementações e experimentos com estruturas de dados, persistência em arquivo, concorrência e particionamento; não depende do Spring.

## Requisitos

- JDK 21 ou superior
- Maven (ou o Maven Wrapper incluído no projeto)

## Compilar e testar

```bash
./mvnw test
```

Para compilar o projeto:

```bash
./mvnw package
```

## Executar o CLI

```bash
./mvnw package
java -cp target/classes br.com.lucasverri.shardinho.cli.ShardinhoCli
```

O CLI aceita os comandos:

| Comando | Descrição |
| --- | --- |
| `put <chave> <valor>` | Salva ou atualiza um valor |
| `get <chave>` | Consulta um valor |
| `delete <chave>` | Remove um valor |
| `size` | Exibe a quantidade de chaves |
| `show` | Mostra todas as entradas |
| `help` | Lista os comandos |
| `exit` ou `quit` | Encerra o programa |

O armazenamento usado pelo CLI é carregado e persistido no arquivo `data/shardinho.wal`, relativo ao diretório de execução. Para iniciar sem os dados anteriores, pare o programa e remova esse arquivo. O CLI usa um codec UTF-8 para chaves e valores; valores podem conter espaços, mas chaves não.

## Componentes

- `KeyValueStore<K, V>` define a interface comum (`get`, `put`, `delete`, `containsKey` e `size`).
- `InMemoryKeyValueStore` usa um `HashMap`; `BTree` fornece uma implementação baseada em árvore B.
- `WriteAheadLog` registra operações em arquivo e `WalKeyValueStore` reaplica o log na inicialização.
- `ConcurrentHashMapKeyValueStore` e `ReadWriteLockedKeyValueStore` exploram alternativas para acesso concorrente.
- `ShardedKeyValueStore`, `HashShardRouter` e `ConsistentHashShardRouter` distribuem chaves entre stores configurados.

Esses componentes são implementações locais/de biblioteca: o CLI atualmente compõe o store em memória com o WAL, mas não integra a árvore B ou os componentes de sharding e concorrência. Sharding aqui não significa distribuição entre processos ou máquinas. O WAL também não tem compactação.

## Exemplo de uso como biblioteca

```java
KeyValueStore<String, String> store = new WalKeyValueStore<>(
    new InMemoryKeyValueStore<>(),
    new WriteAheadLog<>(
        Path.of("data", "shardinho.wal"),
        new WalEntrySerializer<>(new Utf8StringKeyValueCodec())
    )
);

store.put("user:1", "Lucas");
Optional<String> value = store.get("user:1");
```
