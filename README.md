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

## Laboratório de B-tree e sharding

Para acompanhar splits, níveis da B-tree, distribuição entre shards e remapeamento de chaves ao adicionar um shard:

```bash
./mvnw package
java -cp target/classes br.com.lucasverri.shardinho.btree.BTreeAndShardingLab
```

O laboratório também compõe uma B-tree por shard e demonstra que trocar o roteador não migra os dados automaticamente; a cópia das chaves remapeadas é simulada separadamente. Tudo roda na mesma JVM, sem rede ou coordenação distribuída.

Para experimentar interativamente, inicie o JShell depois de compilar:

```bash
jshell --class-path target/classes
```

```java
import br.com.lucasverri.shardinho.btree.BTree;
import java.util.Comparator;
var tree = new BTree<Integer, String>(2, Comparator.naturalOrder());
for (int key : new int[]{10, 20, 5, 6, 12, 30, 7, 17}) tree.put(key, "v" + key);
tree.snapshot()
```

Para observar a estrutura interna passo a passo, execute `BTreeAndShardingLab.main` no debugger e coloque breakpoints em `BTree.splitChild`, `BTree.fillChild`, `BTree.borrowFromPreviousSibling`, `BTree.borrowFromNextSibling` e `BTree.mergeChildren`.

## Arquitetura e proposta
```mermaid
sequenceDiagram
    actor App as Aplicação
    participant Sharded as ShardedKeyValueStore
    participant Router as ShardRouter
    participant Store as Shard KeyValueStore
    participant WAL as WriteAheadLog

    Note over Router: HashShardRouter ou ConsistentHashShardRouter
    Note over Store: InMemory, BTree ou ConcurrentHashMap
    Note over Store: Pode ser envolvido por ReadWriteLockedKeyValueStore

    App->>Sharded: gravar chave e valor
    Sharded->>Router: escolher shard pela chave
    Router-->>Sharded: shard selecionado
    Sharded->>Store: gravar chave e valor

    opt Store configurado com WalKeyValueStore
        Store->>WAL: append da entrada
        WAL-->>Store: entrada persistida
    end

    Store-->>Sharded: operação concluída
    Sharded-->>App: resultado
```

## Fluxo da CLI
O CLI compõe `WalKeyValueStore` sobre `InMemoryKeyValueStore`. B-tree, stores concorrentes e sharding são alternativas independentes de composição; o laboratório demonstra sharding local na mesma JVM, sem rede ou coordenação distribuída.

``` mermaid
sequenceDiagram
  actor User as Usuário
  participant CLI as ShardinhoCli
  participant WKS as WalKeyValueStore
  participant Mem as InMemoryKeyValueStore
  participant WAL as WriteAheadLog

  Note over WAL: Usa o arquivo data/shardinho.wal

  User->>CLI: inicia a aplicação
  CLI->>WKS: abrir store
  WKS->>WAL: solicitar replay
  WAL-->>WKS: registros recuperados
  WKS->>Mem: reconstruir estado

  User->>CLI: comando de escrita
  CLI->>WKS: salvar chave e valor
  WKS->>WAL: append da entrada
  WAL-->>WKS: entrada persistida
  WKS->>Mem: atualizar estado
  WKS-->>CLI: operação concluída

  User->>CLI: show
  CLI->>WKS: listar registros
  WKS->>Mem: consultar registros
  Mem-->>WKS: chave e valor
  WKS-->>CLI: registros
  CLI-->>User: exibir tabela
```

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
