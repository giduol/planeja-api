# planeja-api

API REST em **Spring Boot** para cadastro de cartões, com validação de dados, PostgreSQL e documentação Swagger. É o back-end do [planeja-app](https://github.com/giduol/planeja-app), feito em Angular.

## Tecnologias

Java 25, Spring Boot 4, Spring Data JPA, Bean Validation, PostgreSQL, MapStruct, Lombok e springdoc (Swagger).

## Como rodar

Pré-requisitos: JDK 25 e Docker. O Maven não precisa ser instalado, porque o projeto inclui o Maven Wrapper.

> A variável `JAVA_HOME` precisa apontar para o JDK 25. Com uma versão anterior, o build falha com `release version 25 not supported`.

**1. Inicie um banco local:**

```powershell
docker run -d --name planeja-db -p 5434:5432 -e POSTGRES_DB=planeja -e POSTGRES_USER=planeja -e POSTGRES_PASSWORD=planeja postgres:16-alpine
```

**2. Configure a conexão**, no mesmo terminal em que vai iniciar a API:

```powershell
$env:SPRING_DATASOURCE_URL = "jdbc:postgresql://localhost:5434/planeja"
$env:SPRING_DATASOURCE_USERNAME = "planeja"
$env:SPRING_DATASOURCE_PASSWORD = "planeja"
$env:SPRING_JPA_HIBERNATE_DDL_AUTO = "update"
```

A última variável faz a aplicação criar a tabela `cartao`. Sem ela, a tabela precisa já existir no banco.

**3. Inicie a API:**

```powershell
.\mvnw.cmd spring-boot:run
```

A API fica em `http://localhost:8080`, e a documentação interativa em `http://localhost:8080/swagger-ui/index.html`.

## Endpoints

| Método | Caminho | O que faz | Sucesso |
|---|---|---|---|
| `POST` | `/cartoes` | Cria um cartão | 201 |
| `GET` | `/cartoes` | Lista todos os cartões | 200 |
| `GET` | `/cartoes/{id}` | Mostra um cartão | 200 |
| `PUT` | `/cartoes/{id}` | Atualiza um cartão | 204 |

Exemplo de corpo para criar ou atualizar:

```json
{ "nome": "Cartão principal", "bandeira": "VISA" }
```

Bandeiras aceitas: `VISA`, `MASTERCARD`, `AMERICAN_EXPRESS`, `DINERS` e `ELO`.

### CORS

O navegador só pode chamar a API a partir de `http://localhost:4200`, o endereço local do `planeja-app`. Para liberar outro, altere o `@CrossOrigin` em `CartaoController`.

### Validações

| Situação | Resposta |
|---|---|
| Nome ou bandeira não informados | 422, com a lista `camposInvalidos` |
| Nome com mais de 30 caracteres | 422, com a lista `camposInvalidos` |
| Já existe um cartão com o mesmo nome | 422, com a lista `camposInvalidos` |
| Bandeira fora da lista | 400 |
| Cartão não encontrado | 404 |

```json
{
  "status": 422,
  "message": "Erro de validação.",
  "camposInvalidos": [
    { "campo": "nome", "mensagem": "Já existe um cartão com esse nome" }
  ],
  "timestamp": "2026-12-18T15:32:55.0995066"
}
```

## Testes

Com o banco iniciado e as variáveis configuradas:

```powershell
.\mvnw.cmd test
```

- `CartaoControllerTest`: validação dos campos e CORS. Não usa banco.
- `PlanejaApiApplicationTests`: confere se a aplicação inicia e conecta ao banco.

Para rodar só os testes que não precisam de banco:

```powershell
.\mvnw.cmd test "-Dtest=CartaoControllerTest"
```

## Estrutura

```
src/main/java/io/github/go/planeja/
├── dominio/cartao/   controller, service, validação, repositório, DTOs, mapper e entidade
├── common/           exceções e resultado de validação reutilizáveis
└── infra/            tratamento global de erros
```

As regras de negócio ficam em `CartaoValidator`, e o `GlobalExceptionHandler` transforma as exceções em respostas padronizadas.

## Limitações conhecidas

- Não há endpoint para excluir cartões.
