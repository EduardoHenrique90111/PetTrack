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

Tudo funciona no servidor:

- **Login com e-mail e senha.** No cadastro (nome, e-mail e senha) o e-mail é confirmado uma única vez
  com um código de 6 dígitos; depois a pessoa entra só com e-mail e senha. "Esqueci minha senha" manda
  um código e deixa criar uma senha nova (e encerra as outras sessões). A senha fica só como hash
  PBKDF2 com sal (`Senhas`); 5 senhas erradas seguidas travam a conta por 15 minutos, e cada rede tem
  no máximo 30 erros a cada 15 minutos. Contas antigas, que entravam só com código, criam a senha no
  primeiro acesso. O código vale 10 minutos, é guardado só como hash, trava depois de 5 erros e pode ser
  reenviado a cada 60 s (no máximo 5 por hora). A sessão fica num cookie `HttpOnly` por 30 dias; o app
  Android usa o mesmo login com `Authorization: Bearer`.
- **Dono dos registros.** Só quem publicou encerra o relato, só o tutor responde "é o meu", e cada
  pessoa só vê os próprios avisos.
- **Perfis de animais** com foto e ficha guardados no servidor. "Perdi este pet" publica o alerta com
  a foto e os dados da ficha.
- **Avisos** no painel e também por e-mail (match novo, resposta do tutor, mensagem nova, remoção).
- **Mensagens diretas** entre tutor e quem encontrou, abertas quando o tutor responde "é o meu" ou
  "talvez". Telefone e e-mail nunca aparecem.
- **Níveis, medalhas e ranking do bairro** calculados no servidor a partir do que a pessoa faz.
- **Denúncias e moderação.** Qualquer conta denuncia um registro; moderadores mantêm ou removem, e
  quem publicou é avisado.
- **Mapa interativo** que busca os alertas da área visível e filtra.
- **Busca de endereço com sugestões** enquanto digita, no mapa e na hora de registrar: entende
  "R. Victor Barreto, 2288 - Centro, Canoas - RS", CEP, bairro, cidade e nomes de lugares. O pino
  do relato pode ser arrastado e mostra o endereço do ponto ("Perto de: …"). Os mapas abrem na
  última região vista.
- **10 temas de cor** (6 claros e 4 escuros, incluindo alto contraste), salvos na conta.

## Como rodar

Precisa só do Java 21. O `mvnw` baixa o Maven sozinho na primeira vez.

```bash
./mvnw spring-boot:run          # Linux e macOS
mvnw.cmd spring-boot:run        # Windows
```

Depois abra http://localhost:8080.

No IntelliJ: abra `src/main/java/br/com/faro/FaroApplication.java` e clique no triângulo verde ao
lado de `main`. O projeto foi feito para o Java 21; ele também roda num Java mais novo (como o
openjdk-26 que o IntelliJ baixa), porque o `FaroApplication` libera o Byte Buddy do Hibernate.
Se a porta 8080 estiver ocupada, feche o outro servidor ou rode com `--server.port=8081`.

Testes:

```bash
./mvnw test
```

Por padrão usa um banco H2 em arquivo (`./dados`) e guarda as fotos em `./fotos`.

### E-mail de confirmação (Gmail)

Sem configuração o PetTrack roda em **modo de teste**: em vez de mandar o e-mail, ele escreve a
mensagem (com o código) no terminal onde o servidor está rodando, e a tela de login avisa isso.
Para mandar e-mails de verdade pelo Gmail:

1. Na sua conta Google, ative a **verificação em duas etapas** (Conta Google > Segurança).
2. Abra https://myaccount.google.com/apppasswords, crie uma **senha de app** chamada `PetTrack` e
   copie as 16 letras. Ela não é a senha normal da conta.
3. Copie `config/application.properties.exemplo` para `config/application.properties` (este arquivo
   não vai para o Git) e preencha:

   ```properties
   spring.mail.username=seu.email@gmail.com
   spring.mail.password=abcdefghijklmnop
   ```

4. Rode o servidor a partir da raiz do projeto (no IntelliJ, a pasta de trabalho padrão já é a raiz).
   No começo do log deve aparecer `E-mail ligado: as mensagens saem de seu.email@gmail.com`.

Também dá para usar variáveis de ambiente em vez do arquivo: `PETTRACK_EMAIL_USUARIO` e
`PETTRACK_EMAIL_SENHA` (e `PETTRACK_EMAIL_HOST`/`PETTRACK_EMAIL_PORTA` para outro provedor SMTP).
O link do e-mail aponta para `pettrack.url-publica` (padrão `http://localhost:8080`); se outras
pessoas forem abrir o site, troque pelo endereço público (`PETTRACK_URL`).

### Publicar na internet (Render + Neon)

O repositório já tem `Dockerfile` e `render.yaml`. O plano grátis do Render bloqueia SMTP, então lá os
e-mails saem por um script do Google (Apps Script) na conta do Gmail, chamado por HTTPS.

1. **Banco (Neon):** crie um projeto e copie a *connection string* (`postgresql://...`).
2. **E-mail (Google Apps Script):** em script.google.com crie um projeto com o conteúdo de
   `docs/enviar-email.gs`, rode `testarEnvio` (autoriza o Gmail) e `criarSegredo`, e publique como
   *App da Web* (Executar como: Eu; Acesso: Qualquer pessoa). Copie a URL que termina em `/exec`.
3. **Render:** *New > Blueprint*, escolha este repositório e preencha `DATABASE_URL`,
   `PETTRACK_EMAIL_SCRIPT_URL` e `PETTRACK_EMAIL_SEGREDO` (o valor de `SEGREDO` nas propriedades do
   script). A chave `PETTRACK_CHAVE_DADOS` é gerada pelo Render: não troque depois.

Com o GitHub ligado ao Render, cada `git push` no ramo publicado gera uma nova versão do site sozinho.

As fotos ficam no banco (tabela `foto`), porque o disco do Render é apagado a cada reinício. No plano
grátis o site "dorme" depois de 15 minutos sem uso e leva cerca de 1 minuto para acordar.

### Busca de endereços

A busca usa serviços gratuitos do OpenStreetMap e dos Correios, sempre pelo servidor do PetTrack
(que guarda as respostas em cache e respeita o limite de 1 pedido por segundo do Nominatim):
**Photon** para as sugestões, **Nominatim** para a busca completa e o endereço de um ponto, e
**ViaCEP** para CEP. Não precisa de chave. Se quiser, informe um e-mail de contato em
`PETTRACK_GEO_EMAIL` (o Nominatim pede isso para uso frequente). Para usar outro servidor
(por exemplo um Nominatim próprio), troque `PETTRACK_NOMINATIM_URL`, `PETTRACK_PHOTON_URL` ou
`PETTRACK_VIACEP_URL`.

A precisão depende do mapa do OpenStreetMap: em muitas ruas do Brasil o número da casa não está
cadastrado. Nesse caso a busca acha a rua e avisa, e a pessoa arrasta o pino até o lugar certo.

### Moderadores

Quem pode abrir a tela de Administração fica em `pettrack.moderadores` (ou `PETTRACK_MODERADORES`),
com e-mails separados por vírgula. Se a lista estiver vazia, a **primeira conta confirmada** vira
moderadora, o que facilita testar no seu computador; em produção, preencha a lista.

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
  esses pontos, em passos de 0,1 km. Avistamentos na rua e abrigos ficam no ponto exato. Um
  "encontrado" sem situação informada também fica aproximado. A busca por área do mapa filtra pelo
  ponto público, então pedir caixas cada vez menores não revela o ponto exato.
- **Contato.** Nunca sai na API pública. Quem encontrou e o tutor conversam pelo PetTrack.
- **E-mails cifrados no banco.** O e-mail das contas, dos alertas e dos avisos é gravado cifrado com
  AES-256-GCM (`CifraEmail`): quem copiar o arquivo do banco vê só `v1:...`. Para achar a conta no
  login existe ao lado um índice cego (HMAC-SHA256 do e-mail em minúsculas), que não revela o
  endereço sem a chave. Os logs mostram o e-mail mascarado (`jo***@gmail.com`). E-mails que já
  estavam no banco são cifrados automaticamente na migração V5.
- **Chave de dados.** Na primeira execução é criada `config/chave-dados.txt` (fora do Git). Em
  servidor, prefira a variável `PETTRACK_CHAVE_DADOS` (Base64 de 32 bytes, gere com
  `openssl rand -base64 32`). **Faça backup da chave junto com o backup do banco**: sem ela os
  e-mails não podem ser lidos. Se a chave não bater com a do banco, o servidor não sobe e avisa.
- **Contas.** O código de acesso e o token de sessão são guardados só como hash. A ficha dos pets é
  particular (só o dono vê a foto e os dados até publicar um alerta).
- **Limites contra abuso.** Cada rede (IP) pede no máximo 30 códigos por hora
  (`pettrack.auth.codigos-por-ip-hora`, 0 desliga), para ninguém usar o PetTrack para disparar
  e-mails e queimar a conta do Gmail. Cada conta faz até 20 registros por dia, e um pet só tem um
  alerta aberto por vez. Ninguém recebe correspondência com os próprios registros.

## API

Rotas marcadas com 🔒 exigem login (cookie `pt_sessao` ou `Authorization: Bearer <token>`).

| Método | Caminho | O que faz |
| --- | --- | --- |
| POST | `/api/auth/entrar` | `{"email", "senha"}`: abre a sessão |
| POST | `/api/auth/codigo` | `{"email", "nome"?, "proposito"?}` (`cadastro` ou `senha`): manda o código de 6 dígitos |
| POST | `/api/auth/verificar` | `{"email", "codigo", "senha"?}`: confirma o código (e grava a senha), abre a sessão |
| PUT 🔒 | `/api/usuarios/eu/senha` | `{"senhaAtual"?, "novaSenha"}`: cria ou troca a senha |
| GET | `/api/auth/sessao` | Quem está conectado (`usuario` nulo se ninguém) |
| GET 🔒 | `/api/auth/eu` | O usuário conectado |
| POST | `/api/auth/sair` | Fecha a sessão |
| PUT 🔒 | `/api/usuarios/eu` | `{"nome", "bairro", "tema"}` |
| POST 🔒 | `/api/relatos` (multipart) | Cadastra pet perdido (`tipo=PERDIDO`) ou animal encontrado (`tipo=ENCONTRADO`) e devolve os matches; aceita `animalId` para usar a ficha e a foto do pet |
| GET | `/api/relatos?tipo=&latMin=&latMax=&lonMin=&lonMax=` | Relatos ativos (recentes ou da área do mapa) |
| GET 🔒 | `/api/relatos/meus` | Relatos da conta |
| GET | `/api/relatos/{id}` | Um relato (local privado trocado pelo centro de uma célula de 500 m; `meu` diz se é da conta) |
| GET | `/api/relatos/{id}/foto` | Foto do relato |
| GET | `/api/relatos/{id}/matches` | Matches de um relato |
| POST 🔒 | `/api/relatos/{id}/encerrar` | `{"reencontrado": true}` (só quem publicou) |
| POST 🔒 | `/api/relatos/{id}/denunciar` | `{"motivo": "VENDA", "detalhe"}` |
| GET | `/api/geo/sugestoes?q=&lat=&lon=` | Sugestões de endereço enquanto digita (Photon, com preferência pela região do mapa) |
| GET | `/api/geo/buscar?q=&lat=&lon=` | Busca completa: CEP (ViaCEP), rua e número, bairro, cidade ou lugar (Nominatim + Photon) |
| GET | `/api/geo/endereco?lat=&lon=` | Endereço aproximado de um ponto (204 se não souber) |
| GET | `/api/matches/{id}` | Um match, com `nivel` e distância entre os pontos públicos |
| POST 🔒 | `/api/matches/{id}/resposta` | `{"resposta": "E_MEU" \| "TALVEZ" \| "NAO_E"}` (só o tutor); abre a conversa |
| GET 🔒 | `/api/notificacoes`, `/api/notificacoes/nao-lidas` | Avisos da conta |
| POST 🔒 | `/api/notificacoes/lidas` | Marca todos como lidos |
| GET/POST 🔒 | `/api/animais` | Pets da conta (multipart com `foto`, `nome`, `especie`, `raca`, `porte`…) |
| GET/PUT/DELETE 🔒 | `/api/animais/{id}`, `/api/animais/{id}/foto` | Ficha, edição, remoção e foto do pet |
| GET 🔒 | `/api/conquistas/eu`, `/api/conquistas/ranking` | Nível, medalhas, missões e ranking do bairro no mês |
| POST 🔒 | `/api/conquistas/comparacao` | `{"relatoId"}`: pontos por comparar fotos (até 10 por dia) |
| GET 🔒 | `/api/conversas`, `/api/conversas/{id}` | Conversas e mensagens |
| POST 🔒 | `/api/conversas/{id}/mensagens` | `{"texto"}` |
| GET 🔒 | `/api/moderacao/resumo`, `/denuncias`, `/ocorrencias` | Painel da moderação (só moderadores) |
| POST 🔒 | `/api/moderacao/relatos/{id}/manter`, `/remover` | Decide as denúncias de um registro |
| POST | `/api/relatos/metadados-foto` (multipart) | Lê o GPS e a hora gravados na foto |

## Testes automáticos

`./mvnw test` roda os testes no H2, incluindo login por código, permissões, pets, conversa,
pontos, ranking e moderação (`ContaEPermissoesTest`). O GitHub Actions (`.github/workflows/ci.yml`)
roda também os testes no PostgreSQL 16, compila o app Android e faz um teste de ponta a ponta num
navegador de verdade (`e2e/fluxo.py`): duas pessoas criam conta pelo código do e-mail, cadastram pet,
publicam, confirmam o reencontro, conversam e passam pela moderação.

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
- Push pelo Firebase no app Android (hoje ele consulta os avisos a cada 15 minutos).
- Telas de pets, conversas e conquistas também no app Android (hoje ele tem login, relato, matches e avisos).
