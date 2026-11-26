# Cancelamento de eventos

A aplicação usa Java 17 e o Gradle Wrapper. Inicie o MySQL local antes de subir a aplicação.

```sh
docker compose up -d mysql
./gradlew :infrastructure:bootRun
```

Execute a suíte com `./gradlew test`. Os testes de integração usam H2, sem depender do MySQL ou do Docker.

## Operações

- `POST /events/{id}/cancel` devolve o identificador e o estado `CANCELLED`. A resposta é HTTP 422 quando o evento não existe ou já está cancelado.
- `GET /events/{id}` devolve os dados e o estado do evento. O cabeçalho `X-Public: true` limita a resposta a `id` e `status`. Ambas as representações devolvem HTTP 404 para evento desconhecido.
- O endpoint GraphQL `/graphql` disponibiliza a consulta `eventOfId(id: ID!)` e a mutação `cancelEvent(id: ID!)`.

O agregado `Event` registra o evento de domínio `EventCancelled` ao mudar de estado. O repositório grava a mudança e o JSON do evento na outbox na mesma transação. O `OutboxRelay` publica o JSON, e o `ConsumerQueueGateway` encaminha `event.cancelled` para `CancelEventTicketsUseCase`, que cancela os ingressos daquele evento. A mesma mensagem pode ser processada novamente sem alterar ingressos já cancelados.
