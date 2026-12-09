# PetTrack para Android (US05)

App Android nativo em Java que conversa com o backend desta pasta-mãe.

## Abrir e rodar

1. No Android Studio: **File > Open** e escolha a pasta `android/`. Ele baixa o Gradle 8.7 e o
   Android Gradle Plugin 8.5.2 sozinho.
2. Suba o backend no computador (`./mvnw spring-boot:run` na raiz do repositório).
3. Rode o app num emulador. O endereço padrão do servidor é `http://10.0.2.2:8080`, que é o
   computador visto de dentro do emulador. Num celular de verdade, troque na tela inicial pelo IP
   do computador na rede (ex.: `http://192.168.0.10:8080`).

## Telas

| Tela | Arquivo | O que faz |
| --- | --- | --- |
| Início | `MainActivity`, `activity_main.xml` | Botões "Perdi meu pet", "Encontrei um animal", "Meus avisos"; login pelo código enviado ao e-mail e endereço do servidor |
| Cadastro | `RelatoActivity`, `activity_relato.xml` | Foto pela câmera ou galeria (girada conforme o celular), espécie, porte, situação, nome, raio, local pelo GPS, pelo EXIF da foto ou buscando o endereço/CEP, com "Perto de: rua…" para conferir |
| Animais parecidos | `MatchesActivity`, `item_match.xml` | Fotos lado a lado, semelhança, distância, "é o meu / talvez / não é" (só para o tutor), ver no mapa |
| Meus avisos | `AvisosActivity` | Lista de avisos; tocar abre o match |

## Notificações (Task 4)

`VerificadorAvisosJob` roda a cada 15 minutos (mínimo do Android), busca avisos novos em
`/api/notificacoes` e mostra notificações do sistema. Para o aviso chegar na hora, o próximo passo
é trocar por push com Firebase Cloud Messaging.

## Login

O app usa o mesmo login do site: digite o e-mail, toque em "Enviar código por e-mail", digite os
6 dígitos e toque em "Confirmar código". O token da sessão fica nas preferências do app e vai em
`Authorization: Bearer` em todas as chamadas.

## O que ainda não foi verificado

O GitHub Actions compila o app (`gradle -p android assembleDebug`) a cada envio, mas ele ainda não
foi executado num emulador. A primeira abertura no Android Studio é o teste que falta.

Mínimo: Android 8.0 (API 26). Única dependência: `androidx.core` (para o `FileProvider` da câmera).
