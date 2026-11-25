# Faro

Plataforma geolocalizada para reencontrar pets perdidos. O tutor cadastra a foto e o último local
em que viu o pet; quem encontra ou avista um animal tira uma foto e marca o local. O Faro compara
cor, padrão da pelagem, porte e aparência dentro de um raio de distância e avisa o tutor quando
surge um animal parecido.

Este repositório é o backend em **Java 21 + Spring Boot 3**, com uma página web simples para testar.

## Como rodar

```bash
mvn spring-boot:run
# abra http://localhost:8080
```

Testes:

```bash
mvn test
```

Por padrão usa um banco H2 em arquivo (`./dados`) e guarda as fotos em `./fotos`.
Para Postgres: `mvn spring-boot:run -Dspring-boot.run.profiles=postgres` com
`DATABASE_URL`, `DATABASE_USER` e `DATABASE_PASSWORD`.

## Como funciona o match

1. **Foto.** `ExtratorCaracteristicas` recorta o quadrado central, estima o que é animal e o que é
   fundo (as bordas da foto são tratadas como fundo), agrupa as cores (k-means em CIELAB) e devolve
   as cores principais, uma assinatura de cor e o padrão (sólido, bicolor, tricolor, malhado).
   `EmbedderCores` gera um vetor de aparência para comparação por cosseno.
2. **Filtros duros** (`MotorMatch`): tipo oposto (perdido x encontrado), espécie compatível,
   distância até o raio do caso (10 km padrão, 2 a 30 km), avistamento depois do sumiço e em até 60 dias.
3. **Nota** = 0,40 visual + 0,25 cor + 0,15 atributos + 0,15 proximidade + 0,05 tempo.
   A partir de 0,45 aparece na lista; a partir de 0,62 o tutor é avisado.
4. **Avisos** (`NotificacaoService`): no máximo 5 por caso a cada 24 h; quando quem encontrou está
   com o animal, o aviso sai sempre. O tutor responde "é o meu", "talvez" ou "não é", e quem
   encontrou é avisado nos dois primeiros casos.

Pesos e limiares ficam em `application.properties` (`faro.match.*`). São **suposições iniciais**,
copiadas do protótipo em Python, e devem ser calibrados com pares reais.

## API

| Método | Caminho | O que faz |
| --- | --- | --- |
| POST | `/api/relatos` (multipart) | Cadastra pet perdido (`tipo=PERDIDO`) ou animal encontrado (`tipo=ENCONTRADO`) e devolve os matches |
| GET | `/api/relatos?tipo=` | Relatos ativos recentes |
| GET | `/api/relatos/{id}` | Um relato (sem contato; local do pet perdido deslocado em até 300 m) |
| GET | `/api/relatos/{id}/foto` | Foto do relato |
| GET | `/api/relatos/{id}/matches` | Matches de um relato |
| POST | `/api/relatos/{id}/encerrar` | `{"reencontrado": true}` |
| GET | `/api/matches/{id}` | Um match |
| POST | `/api/matches/{id}/resposta` | `{"resposta": "E_MEU" \| "TALVEZ" \| "NAO_E"}` |
| GET | `/api/notificacoes?contato=` | Avisos de um contato |

Campos do cadastro: `tipo`, `foto`, `latitude`, `longitude`, `contato` (obrigatórios) e
`especie`, `porte`, `situacao`, `nomePet`, `descricao`, `raioKm`, `vistoEm` (opcionais).

## Próximos passos

- Trocar `EmbedderCores` por um serviço de visão (OpenCLIP ou DINOv2 com recorte por YOLO + SAM),
  implementando a interface `Embedder`.
- Postgres com PostGIS (`ST_DWithin`) e pgvector no lugar do pré-filtro por caixa em memória.
- Login por código (telefone ou e-mail): hoje `/api/notificacoes` não tem autenticação.
- Envio real de push, e-mail e SMS/WhatsApp implementando `CanalNotificacao`.
- Chat entre tutor e quem encontrou, e o aplicativo de celular.
