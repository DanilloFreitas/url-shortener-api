# URL Shortener API

API REST de encurtador de URLs construída com **Java 17** e **Spring Boot 3**.

## Tecnologias

| Tecnologia | Versão | Uso |
|---|---|---|
| Java | 17 | Linguagem principal |
| Spring Boot | 3.2.5 | Framework |
| Spring Data JPA | 3.2.5 | Persistência |
| Spring Validation | 3.2.5 | Bean Validation |
| H2 Database | runtime | Banco in-memory (dev) |
| Lombok | latest | Redução de boilerplate |
| JUnit 5 + Mockito | latest | Testes unitários |

## Arquitetura em camadas

```
Controller → Service → Repository → Database
     ↑                                  ↓
   DTOs              Url Entity ←───────┘
     ↑
GlobalExceptionHandler (@ControllerAdvice)
```

## Endpoints

### `POST /api/v1/shorten`

Encurta uma URL longa.

**Body:**
```json
{
  "url": "https://www.exemplo.com/pagina-muito-longa",
  "expiresAt": "2025-12-31T23:59:59"
}
```
> `expiresAt` é opcional. Se omitido, o link não expira.

**Resposta `201 Created`:**
```json
{
  "shortUrl": "http://localhost:8080/aB3kZ9",
  "originalUrl": "https://www.exemplo.com/pagina-muito-longa",
  "hash": "aB3kZ9",
  "expiresAt": "2025-12-31T23:59:59",
  "createdAt": "2025-06-01T10:30:00"
}
```

**Resposta `422 Unprocessable Entity` (URL inválida):**
```json
{
  "type": "https://api.urlshortener.com/errors/validation",
  "title": "Erro de validação",
  "status": 422,
  "detail": "Um ou mais campos falharam na validação.",
  "errors": {
    "url": "Formato de URL inválido. Certifique-se de incluir http:// ou https://"
  }
}
```

---

### `GET /{hash}`

Redireciona para a URL original.

| Situação | HTTP Status |
|---|---|
| Hash válido e não expirado | `302 Found` + header `Location` |
| Hash não encontrado | `404 Not Found` |
| Link expirado | `410 Gone` |

---

## Como executar

### Pré-requisitos
- Java 17+
- Maven 3.8+

### Rodando a aplicação
```bash
./mvnw spring-boot:run
```

### Rodando os testes
```bash
./mvnw test
```

### Console H2 (banco de dados visual)
Acesse `http://localhost:8080/h2-console` com:
- **JDBC URL:** `jdbc:h2:mem:urlshortenerdb`
- **User:** `sa`
- **Password:** *(vazio)*

---

## Exemplos com curl

```bash
# Criar link sem expiração
curl -X POST http://localhost:8080/api/v1/shorten \
  -H "Content-Type: application/json" \
  -d '{"url": "https://github.com"}'

# Criar link com expiração
curl -X POST http://localhost:8080/api/v1/shorten \
  -H "Content-Type: application/json" \
  -d '{"url": "https://github.com", "expiresAt": "2025-12-31T23:59:59"}'

# Seguir o redirect
curl -L http://localhost:8080/SEU_HASH
```

