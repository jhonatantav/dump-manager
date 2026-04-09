# Dump Manager

CLI simples em Java 17 com Maven para gerar dumps do PostgreSQL usando `~/.pgpass`
e restaurar dumps usando conexões persistidas em `./databases`.

## O que faz

- gera dump com conexões do `~/.pgpass`
- restaura dump usando conexões salvas em `./databases`
- permite cadastrar um novo destino de restore pelo terminal
- salva dumps em `./dumps/<database>`
- não solicita senha manualmente no dump
- usa a senha salva em `./databases` no restore
- exibe logs simples de sucesso e erro no console

## Pré-requisitos

- Java 17+
- Maven 3.9+
- cliente do PostgreSQL instalado no sistema:
  - `pg_dump`
  - `psql`
- arquivo `~/.pgpass` configurado para os dumps

Exemplo de `~/.pgpass`:

```text
localhost:5432:postgres:postgres:minha-senha
psql-coopercompany-portal-prod-eastus-001:5432:portal:app_user:minha-senha
```

## Executar

```bash
mvn clean package
java -jar target/dump-manager-1.0-SNAPSHOT.jar
```

## Executar testes

```bash
mvn test
```

## Fluxo da aplicação

### Gerar dump

1. escolher `1 - Gerar dump`
2. selecionar uma conexão do `~/.pgpass`
3. executar `pg_dump`
4. salvar o arquivo em `./dumps/<database>/`

### Restaurar dump

1. escolher `2 - Restaurar dump`
2. selecionar um destino salvo em `./databases`
3. ou escolher `Cadastrar nova`
4. informar `host`, `porta`, `database`, `user` e `password`
5. escolher o arquivo de dump
6. executar `psql`

## Estrutura da pasta `databases`

Cada conexão de restore fica em um arquivo `.properties` em `./databases`.

Exemplo:

```properties
host=localhost
port=5432
database=member_portal_local
user=postgres
password=postgres
```

## Comandos executados

### Dump

```bash
pg_dump -h <host> -p <port> -U <user> -d <database> -f dumps/<database>/<host>-<timestamp>.sql
```

### Restore

```bash
psql -h <host> -p <port> -U <user> -d <database> -f dumps/<database-origem>/<arquivo>.sql
```

## Observações

- `~/.pgpass` continua sendo usado só para dump
- restore usa destinos salvos em `./databases`
- `./dumps` e as subpastas por database são criadas automaticamente
- `./databases` contém senhas em texto plano, então não versionar essa pasta

