# Faro

Plataforma geolocalizada para reencontrar pets perdidos. O tutor cadastra a foto e o último local
em que viu o pet; quem encontra ou avista um animal tira uma foto e marca o local. O Faro compara
cor, padrão da pelagem, porte e aparência dentro de um raio de distância e avisa o tutor quando
surge um animal parecido.

Este repositório tem:

- o backend em **Java 21 + Spring Boot 3**, com uma página web (cadastro, mapa e avisos);
- o app Android em Java, na pasta [`android/`](android/README.md);
- o serviço de visão computacional (OpenCLIP), na pasta [`visao/`](visao/servico.py).

## Interface do PetTrack

A página em `src/main/resources/static` é um app web responsivo (celular e computador, instalável
pelo navegador) com as telas: entrar, início, mapa de alertas, reconhecimento por foto, registrar
relato (perdido, encontrado ou avistamento), perfil do animal, cadastro de pet, meu painel,
conquistas e moderação. Capturas em [`docs/telas/`](docs/telas).

Partes que ainda não têm servidor e aparecem marcadas como **Prévia** na tela: login por código no
e-mail (qualquer código de 6 dígitos entra), cadastro de pets e pontos de conquistas (salvos só no
aparelho), ranking do bairro, mensagens diretas e fila de denúncias.

## Como rodar

Precisa só do Java 21. O `mvnw` baixa o Maven sozinho na primeira vez.

```bash
./mvnw spring-boot:run          # Linux e macOS
mvnw.cmd spring-boot:run        # Windows
```

Depois abra http://localhost:8080.

Testes:

```bash
./mvnw test
```

Por padrão usa um banco H2 em arquivo (`./dados`) e guarda as fotos em `./fotos`.

### PostgreSQL

```bash
docker compose up -d                                         # sobe o Postgres 16
./mvnw spring-boot:run -Dspring-boot.run.profiles=postgres      # usa faro/faro em localhost:5432
```

O esquema é criado pelo Flyway (`src/main/resources/db/migration`). Outros servidores:
`DATABASE_URL`, `DATABASE_USER` e `DATABASE_PASSWORD`. Para rodar os testes também no Postgres:
`FARO_TESTE_POSTGRES=jdbc:postgresql://localhost:5432/faro_teste ./mvnw test`.

### Visão computacional

Sem configuração, o backend usa um comparador leve de cores. Para usar o OpenCLIP:

```bash
cd visao && pip install -r requirements.txt && uvicorn servico:app --port 8001
FARO_VISAO_URL=http://localhost:8001 ./mvnw spring-boot:run
```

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

As telas e os avisos mostram só o nível ("muito parecido" a partir de 0,75, "parecido" a partir
de 0,62), nunca porcentagem: a nota não foi calibrada e semelhança não confirma que é o mesmo
animal. "É o meu" encerra os dois casos como reencontrados. Cada vetor de aparência é gravado com
o nome do modelo que o gerou; vetores de modelos diferentes não se comparam, e a nota é refeita sem
a parte visual.

Pesos e limiares ficam em `application.properties` (`faro.match.*`). São **suposições iniciais**,
copiadas do protótipo em Python, e devem ser calibrados com pares reais.

## Privacidade

- **Fotos.** Toda foto é endireitada pela orientação do celular e regravada como JPEG sem
  metadados: o GPS, o aparelho e a data não chegam a quem baixa a foto. O GPS original é lido antes,
  só para preencher o local do cadastro. Fotos com mais de 40 megapixels são recusadas
  (`faro.fotos.max-pixels`). Fotos antigas (`.img`) são limpas na hora de serem publicadas.
- **Local.** O ponto do pet perdido e o de quem "está com ele" aparecem como o centro de uma célula
  fixa de cerca de 500 m (`Geo.centroDaCelula`, `LocalPublico`); a distância mostrada é medida entre
  esses pontos, em passos de 0,1 km. Avistamentos na rua e abrigos ficam no ponto exato.
- **Contato.** Nunca sai na API pública.
- **Ainda falta:** login. Hoje qualquer pessoa pode encerrar um caso, responder um match ou ler os
  avisos de um contato; isso entra na Fase 3 (login por código enviado ao e-mail).

## API

| Método | Caminho | O que faz |
| --- | --- | --- |
| POST | `/api/relatos` (multipart) | Cadastra pet perdido (`tipo=PERDIDO`) ou animal encontrado (`tipo=ENCONTRADO`) e devolve os matches |
| GET | `/api/relatos?tipo=` | Relatos ativos recentes |
| GET | `/api/relatos/{id}` | Um relato (sem contato; local privado trocado pelo centro de uma célula de 500 m) |
| GET | `/api/relatos/{id}/foto` | Foto do relato |
| GET | `/api/relatos/{id}/matches` | Matches de um relato |
| POST | `/api/relatos/{id}/encerrar` | `{"reencontrado": true}` |
| GET | `/api/matches/{id}` | Um match, com `nivel` (`MUITO_PARECIDO`, `PARECIDO`, `POSSIVEL`) e distância entre os pontos públicos |
| POST | `/api/matches/{id}/resposta` | `{"resposta": "E_MEU" \| "TALVEZ" \| "NAO_E"}` |
| GET | `/api/notificacoes?contato=` | Avisos de um contato |
| POST | `/api/relatos/metadados-foto` (multipart) | Lê o GPS e a hora gravados na foto |

Campos do cadastro: `tipo`, `foto`, `contato` (obrigatórios), `latitude` e `longitude`
(obrigatórios só se a foto não tiver GPS gravado) e `especie`, `porte`, `situacao`, `nomePet`,
`descricao`, `raioKm`, `vistoEm` (opcionais).

## Quadro do projeto

| Cartão | Onde está |
| --- | --- |
| US01 foto e banco de dados | `RelatoController`, `RelatoService`, Flyway + PostgreSQL, página web |
| US02 comparar com o banco | `MotorMatch`, `ExtratorCaracteristicas`, `EmbedderRemoto` + `visao/` |
| US03 localização com a foto | `MetadadosFoto` (GPS do EXIF), mapa e GPS do aparelho na página e no app |
| US04 ver a localização no mapa | Mapa de casos e mapa de cada match (Leaflet + OpenStreetMap) |
| US05 app Android | Pasta `android/`, com câmera, GPS e notificações |

## Próximos passos

- Testar o serviço `visao/` com fotos reais e acrescentar o recorte do animal (YOLO + SAM).
- PostGIS (`ST_DWithin`) e pgvector no lugar do pré-filtro por caixa.
- Login por código (telefone ou e-mail): hoje `/api/notificacoes` não tem autenticação.
- Envio real de push, e-mail e SMS/WhatsApp implementando `CanalNotificacao`.
- Chat entre tutor e quem encontrou; push pelo Firebase no app Android.
