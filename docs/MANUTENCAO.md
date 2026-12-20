[← Voltar à apresentação](../README.md)

# Manual de manutenção

Este guia é para você mexer na Caverna dos CLTs sozinho: achar onde fica cada coisa, fazer mudanças pequenas com segurança e publicar versões novas. Não precisa ler tudo de uma vez. Use o índice e volte quando precisar.

1. [Como o projeto funciona](#1-como-o-projeto-funciona)
2. [Programas para instalar](#2-programas-para-instalar)
3. [Rodar no seu computador](#3-rodar-no-seu-computador)
4. [Onde fica cada coisa](#4-onde-fica-cada-coisa)
5. [Tarefas comuns, passo a passo](#5-tarefas-comuns-passo-a-passo)
6. [Testes](#6-testes)
7. [Configurações e chaves](#7-configurações-e-chaves)
8. [Quando algo quebra](#8-quando-algo-quebra)
9. [Como estudar](#9-como-estudar)

---

## 1. Como o projeto funciona

A Caverna dos CLTs tem quatro partes. Elas vivem neste mesmo repositório do GitHub.

| Parte | Pasta | Feita com | Onde roda |
| --- | --- | --- | --- |
| Programa do PC | `desktop/` | Telas em JavaScript, HTML e CSS; parte interna em Rust (Tauri) | No Windows de quem instala |
| App do celular | `android-native/` | Java (Android nativo) | No Android de quem instala |
| Servidor (contas e dados) | `supabase/` | Banco PostgreSQL (SQL) e funções em TypeScript | No Supabase, na nuvem |
| Site | `public/` e `worker.js` | HTML e CSS | Na Cloudflare |

O caminho de uma informação é este:

```
Tela do PC (JavaScript) ──invoke("comando")──► Rust (desktop/src-tauri) ──► Supabase
App Android (Java) ────────────────────────────────────────────────────────► Supabase
Site (public/) ──► só apresentação e downloads; não acessa contas
```

- **Supabase** guarda tudo que é da conta: perfil, biblioteca, amigos, mensagens e conquistas. PC e celular leem e gravam lá, e por isso a coleção aparece igual nos dois.
- **GitHub Actions** (aba *Actions* do repositório) compila e publica as versões automaticamente. Você não precisa gerar o instalador nem o APK na mão.
- **Cloudflare** publica o site sozinha a cada mudança na branch `main`.

---

## 2. Programas para instalar

| Programa | Para quê | Onde baixar |
| --- | --- | --- |
| **Git** | Baixar o projeto e enviar mudanças | git-scm.com |
| **VS Code** | Editar o código | code.visualstudio.com |
| **Node.js 22** (versão LTS) | Rodar as telas do PC e os testes | nodejs.org |
| **Rust** | Compilar a parte interna do PC | rustup.rs |
| **Visual Studio Build Tools**, com "Desenvolvimento para desktop com C++" | Necessário para o Rust no Windows | visualstudio.microsoft.com |
| **Android Studio** (já traz o JDK 17) | Abrir e rodar o app do celular | developer.android.com/studio |
| **GitHub Desktop** (opcional) | Usar o Git com botões, sem comandos | desktop.github.com |

Extensões úteis do VS Code: *Portuguese (Brazil) Language Pack*, *rust-analyzer* e *GitLens*.

---

## 3. Rodar no seu computador

### Baixar o projeto

```bash
git clone https://github.com/Elvash-prog/batcavernaclt.git
cd batcavernaclt
```

### Programa do PC

```bash
cd desktop
npm ci          # instala as dependências (só na primeira vez ou quando mudarem)
npm run dev     # abre o programa em modo de desenvolvimento
```

O `npm run dev` abre a Caverna dos CLTs de verdade, ligado à sua conta. Quando você salva um arquivo `.js` ou `.css`, a tela se atualiza sozinha. Mudanças nos arquivos `.rs` (Rust) recompilam o programa, o que demora um pouco mais.

> `npm run dev:web` abre só as telas no navegador, sem a parte em Rust. Serve para mexer em visual, mas os dados da conta não carregam.

### App do celular

1. Abra o Android Studio e escolha **Open**. Selecione a pasta `android-native`.
2. Espere o Gradle terminar de sincronizar; a primeira vez demora.
3. Conecte o celular com a *Depuração USB* ligada, ou crie um emulador, e clique em ▶ **Run**.

### Site

Basta abrir `public/index.html` no navegador para ver o visual. A versão publicada sai sozinha quando a mudança chega na `main`.

---

## 4. Onde fica cada coisa

### Programa do PC: telas (`desktop/src/`)

Cada tela costuma ter um par de arquivos: `nome.js` para o comportamento e `nome.css` para o visual. Os arquivos com número de versão maior (`-v4`) são os atuais; os antigos ainda existem porque os novos se apoiam neles.

| O que você vê | Arquivos |
| --- | --- |
| Moldura do app: menu lateral, navegação, presença | `cavern-shell.js`, `cavern-shell.css`, `shell-v4.css` |
| Núcleo, que liga tudo e conversa com o Rust | `app.js`. A função `invoke(...)` chama os comandos do Rust |
| Ponto de entrada, que carrega todos os arquivos | `main.tsx` |
| Início | `home-v3.js`, `home-v3.css`, `dashboard-studio.*`, `continuity.*` |
| Biblioteca: grade, filtros e sorteio do backlog | `library-v4.js`, `library-v4.css`, `library-query.*`, `library-cards.css` |
| Detalhes de um título | `details-v4.js`, `details-v4.css` |
| Conquistas | `achievements-view.*` |
| Comunidade e amigos | `social-overview.*`, `social-v4.css`, `friend-profile.*`, `friend-presence.js` |
| Conversas (chat) | `chat-v4.*`, `chat-studio.css`, `chat-delivery.*`, `chat-images.*` |
| Indicações | `recommend-v4.css` e trechos em `app.js` |
| Listas | `lists-studio.*`, `lists-v4.css` |
| Clube do mês | `clubs.js`, `clubs-model.js`, `clubs-v4.css` |
| Desafios entre amigos | `challenges.*` |
| Retrospectiva do ano | `retrospective.*` |
| Feed de jogos | `game-feed.*`, `game-feed-model.js` |
| Configurações | `settings-v4.js`, `settings-v4.css` |
| Temas e cores | lista de temas em `redesign.js` (procure `Caverna:{bg:`); efeitos dos temas vivos em `living-themes.*`; ajustes em `appearance.*` |
| Tela de primeira abertura | `first-run.js`, com o visual em `living-themes.css` |
| Widget da área de trabalho | `widget.js`, `widget.css`, `widget-model.js` e a página `desktop/widget.html` |

Para achar um texto que aparece na tela, use **Ctrl+Shift+F** no VS Code e procure a frase exata. Quase sempre ela está num desses arquivos.

### Programa do PC: parte interna (`desktop/src-tauri/src/`)

| Arquivo | Faz o quê |
| --- | --- |
| `main.rs` | Registra todos os comandos que as telas chamam (`invoke`) e abre a janela |
| `game_detection.rs` | Detecta jogos abertos pelo executável e conta o tempo |
| `steam_local.rs` | Lê conquistas da Steam guardadas no PC |
| `desktop_widget.rs` | Janela do widget |
| `update_install.rs` | Baixa e instala atualizações do programa |
| `native_auth.rs`, `session_persistence.rs` | Login e sessão |
| `progress_outbox.rs` | Fila de horas e conquistas esperando internet |

Versão e configurações do programa ficam em `desktop/src-tauri/tauri.conf.json`.

### App do celular (`android-native/app/src/main/java/dev/gamersclt/batcaverna/nativeapp/`)

Os textos do Android ficam escritos dentro do próprio código Java; procure a frase com Ctrl+Shift+F.

| O que você vê | Arquivos |
| --- | --- |
| Navegação e abas | `MainActivity.java` |
| Início | `HomeView.java`, `HomeHero.java`, `HomeContinue.java`, `DashboardView.java` |
| Biblioteca | `AccountDataView.java`, `LibraryGrid.java`, `LibraryCard.java`, `LibraryTabs.java` |
| Biblioteca sem internet | `LibraryCache.java` |
| Detalhes de um título | `TitleDetailsDialog.java`, `TitleDetailsHero.java` |
| Editar um título | `ItemEditorDialog.java` |
| Conquistas | `AchievementsView.java` |
| Amigos e conversas | `FriendsDataView.java`, `ChatHubView.java`, `FriendProfileSheet.java` |
| Clube do mês (votações, ranking, prêmios) | `FriendClubs.java`, `ClubAwardsCard.java`; PC: `clubs.js`, `clubs-model.js`; banco: `clt_clubs`, `clt_club_awards`, `clt_club_month_awards` |
| Configurações | `SettingsSheet.java`, `SettingsMenu.java`, `PublicLinkCard.java` |
| Cores dos temas | `NativeTheme.java` (lista `COLORS`) e `ThemeScene.java` (fundo animado) |
| Comunicação com o servidor | `AccountRepository.java`, `NativeBackend.java`, `SupabaseAuthClient.java` |
| Widgets da tela inicial | `NowPlayingWidget.java`, `FriendsWidget.java`, `RhythmWidget.java`, `ChallengeWidget.java`, `ClubWidget.java` |
| Atualização do APK | `AppUpdater.java`, `UpdatePolicy.java` |

A versão do app fica em `android-native/app/build.gradle` (`versionCode` e `versionName`).

### Servidor (`supabase/`)

| Pasta | O que é |
| --- | --- |
| `supabase/migrations/` | Todas as mudanças do banco, em ordem de data. O nome do arquivo começa com a data e a hora |
| `supabase/functions/` | Funções do servidor: `native-api` e `bright-api` (catálogos, Steam, Retro), `send-push` (notificações), `media-upload` (imagens), entre outras |

O painel fica em supabase.com, projeto `luoqlhgfmixvfqbfcdoc`. Lá você vê as tabelas (*Table Editor*), roda SQL (*SQL Editor*) e lê os registros de erro (*Logs*).

### Site

| Arquivo | O que é |
| --- | --- |
| `public/index.html` | Página inicial |
| `public/privacidade.html` | Aviso de privacidade |
| `public/marketing/site.css` | Visual do site inteiro |
| `public/marketing/og.jpg` | Imagem que aparece ao colar o link no WhatsApp e no Discord |
| `public-library.js` | Página pública da coleção (`/c/<código>`) |
| `worker.js` | Lista de arquivos que o site pode entregar. **Arquivo novo em `public/` precisa ser adicionado aqui**, senão ele responde erro 410 |

---

## 5. Tarefas comuns, passo a passo

### O jeito seguro de fazer qualquer mudança

Nunca mexa direto na `main`. O fluxo é sempre este:

1. Crie uma branch: `git checkout -b minha-mudanca`.
2. Faça a mudança e teste no seu computador (seção 3).
3. Rode os testes (seção 6).
4. Envie a mudança:
   ```bash
   git add -A
   git commit -m "Descreva a mudança"
   git push -u origin minha-mudanca
   ```
5. No GitHub, abra um **Pull Request** da sua branch para a `main`.
6. Espere os testes automáticos ficarem verdes (✓).
7. Clique em **Squash and merge**.

Se algo der errado depois, o GitHub guarda tudo. Dá para desfazer com o botão **Revert** no Pull Request.

### Mudar um texto

1. Procure a frase com Ctrl+Shift+F no VS Code.
2. Troque o texto e salve.
3. Confira na tela com `npm run dev` (PC) ou ▶ Run (Android).
4. Siga o fluxo seguro acima.

> Alguns testes conferem textos específicos. Se um teste falhar depois da troca, abra o arquivo do teste citado no erro e atualize o texto esperado.

### Mudar uma cor

- **Cor de um tema no PC:** em `desktop/src/redesign.js`, cada tema tem `bg` (fundo), `panel` (cartões), `accent` (destaque) e outras cores em formato `#rrggbb`.
- **Cor de um tema no Android:** em `NativeTheme.java`, na lista `COLORS`.
- **Cor de uma tela específica:** no `.css` daquela tela.

### Publicar uma versão nova do PC

Exemplo indo de 2.3.14 para 2.3.15.

1. Troque o número da versão nestes 5 lugares:
   - `desktop/package.json`: linha `"version"`.
   - `desktop/package-lock.json`: as duas primeiras linhas `"version"`, no topo do arquivo.
   - `desktop/src-tauri/tauri.conf.json`: `"version"`.
   - `desktop/src-tauri/Cargo.toml`: `version =`, no bloco `[package]`.
   - `desktop/src-tauri/Cargo.lock`: procure `name = "batcaverna-clt-desktop"`; a linha de baixo é a versão.
2. Renomeie `desktop/release-notes-2.3.14.txt` para `release-notes-2.3.15.txt` e escreva as novidades nele. É esse texto que aparece no aviso de atualização.
3. Faça o fluxo seguro (branch, Pull Request, testes verdes, merge).
4. No GitHub, vá em **Code → Branches → New branch**. Dê o nome `release-desktop-2.3.15` e crie a partir da `main`.
5. Essa branch dispara o workflow **Release desktop Windows**. Ele leva uns 15 minutos para:
   - compilar o instalador;
   - publicar em *Releases* como `desktop-v2.3.15`;
   - mandar o arquivo para o Google Drive.

   Depois, o workflow **Conferir downloads oficiais** atualiza sozinho os botões do site. Os programas instalados recebem o aviso de atualização.

### Publicar uma versão nova do Android

1. Em `android-native/app/build.gradle`:
   - some 1 ao `versionCode`, por exemplo de 178 para 179;
   - troque o `versionName`, por exemplo de `'2.3.12'` para `'2.3.13'`.
2. Renomeie `android-native/release-notes-2.3.12.txt` para `release-notes-2.3.13.txt` e escreva as novidades.
3. Faça o fluxo seguro. Ao chegar na `main`, o workflow **Android nativo** cria sozinho:
   - o APK assinado;
   - a release `android-v2.3.13`;
   - o pacote `.aab` da Play Store.

> O `versionCode` sempre precisa aumentar. O Android recusa atualizar para um número igual ou menor.

### Numeração a partir da 1.0

A versão oficial é a **1.0.0** (PC e Android). As próximas seguem 1.0.1, 1.0.2, 1.1.0… O `versionCode` do Android da 1.0.0 é 183 (o mesmo da antiga 2.3.17, para não pedir reinstalação); a próxima versão usa 184.

Os PCs que ainda estão na antiga 2.3.20 não recebem versões 1.x pelo atualizador automático, porque ele só aceita número maior. Para entrar na linha 1.x, basta reinstalar pelo site; conta e biblioteca continuam as mesmas. O conferidor de downloads (`tools/releases/delivery.py`) considera a linha 1.x mais nova que as numerações antigas (0.x e 2.x).

### Como escrever as notas da versão

O texto do `release-notes-X.txt` aparece para quem usa o app (aviso de atualização e página de downloads). Regras:

- Primeira linha: `Caverna dos CLTs X.Y.Z`. Depois, só as seções que tiverem itens, nesta ordem: **Novidades**, **Mudanças**, **Correções**.
- Um item por linha, começando com `- `, em uma frase curta e objetiva. Diga o que mudou e onde, sem explicar como foi feito.
- Só o que a pessoa percebe ao usar o app. Fica de fora: testes, ajustes internos, ferramentas só da equipe (como a central de denúncias), nomes de arquivos, tabelas e serviços.
- Sem exclamações, emojis, "agora você pode" ou adjetivos ("incrível", "muito mais rápido"). Use a voz neutra: "A busca aceita filtros por plataforma." em vez de "Agora você pode filtrar…".
- Correções no formato "Corrigido: <o problema que a pessoa via>."
- Se a versão só tiver ajustes internos, escreva uma linha: `- Correções e melhorias de estabilidade.`

Exemplo:

```
Caverna dos CLTs 1.0.1

Novidades
- O aplicativo passa a se chamar Caverna dos CLTs. Conta, biblioteca e configurações continuam as mesmas.

Correções
- Corrigido: a janela de denúncia mostrava os motivos desalinhados.
```

### Atualizar o site

1. Edite `public/index.html` ou `public/marketing/site.css`.
2. Se criar um arquivo novo em `public/`, adicione o caminho dele na lista `presentation` do `worker.js`.
3. Faça o fluxo seguro. A Cloudflare publica em um ou dois minutos depois do merge.

> **Não mude o formato dos botões de download** (`<a class="download-option" ...>` com o `<small>Versão ...</small>`). O workflow de entrega procura exatamente esse formato para atualizar as versões sozinho.

### Mudar o banco de dados

1. Crie um arquivo em `supabase/migrations/` com data e hora no nome, por exemplo `20270110120000_minha_mudanca.sql`, e escreva o SQL.
2. Aplique no banco de produção. Duas formas:
   - **Painel do Supabase:** abra o *SQL Editor*, cole o conteúdo do arquivo e clique em **Run**.
   - **Supabase CLI:** `supabase link --project-ref luoqlhgfmixvfqbfcdoc` e depois `supabase db push`.
3. Faça o fluxo seguro para guardar o arquivo no repositório.

> Cuidado redobrado aqui. Teste o SQL antes, de preferência num projeto de teste do Supabase, e nunca rode `DROP` ou `DELETE` sem `WHERE` em produção. Os backups automáticos existem (veja `docs/RECOVERY.md`), mas restaurar dá trabalho.

### Atualizar as funções do servidor

As funções em `supabase/functions/` **não** são publicadas no merge. Depois do merge, vá em **Actions → Provider API controls → Run workflow**, com a branch `main`, para publicar `native-api` e `bright-api`.

---

## 6. Testes

Os testes conferem automaticamente se o programa continua funcionando. Rode-os antes de abrir um Pull Request:

```bash
cd desktop
npm test            # testes do programa do PC (rápido)
npm run test:ui     # abre as telas num navegador invisível e clica em tudo (mais lento)
```

```bash
# na raiz do projeto
npm test            # testes do servidor e do site
```

Para o Android, rode os testes pelo Android Studio (clique com o botão direito na pasta `app/src/test` e escolha **Run Tests**) ou com `./gradlew test` dentro de `android-native`.

No GitHub, os mesmos testes rodam sozinhos em cada Pull Request: verde (✓) passou, vermelho (✗) falhou. Clique em **Details** para ver o erro.

---

## 7. Configurações e chaves

Chaves e senhas **nunca** vão no código. Elas ficam guardadas nestes três lugares (aqui estão só os nomes):

### GitHub: Settings → Secrets and variables → Actions

| Nome | Para quê |
| --- | --- |
| `TAURI_SIGNING_PRIVATE_KEY`, `TAURI_SIGNING_PRIVATE_KEY_PASSWORD` | Assinar as atualizações do PC. **Se perder, o programa instalado para de aceitar atualizações** |
| `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD` | Assinar o APK. **Se perder, o app instalado não aceita atualizar.** Guarde uma cópia do keystore num lugar seguro, fora do GitHub |
| `GDRIVE_SERVICE_ACCOUNT_JSON` | Enviar os arquivos para o Google Drive |
| `SUPABASE_ACCESS_TOKEN`, `SUPABASE_DB_PASSWORD` | Publicar funções e fazer backups |
| `BATCAVERNA_BACKUP_SERVICE_KEY`, `BACKUP_GPG_PUBLIC_KEY`, `B2_BACKUP_KEY_ID`, `B2_BACKUP_APPLICATION_KEY` | Backups criptografados |
| Variáveis (aba *Variables*): `GDRIVE_WINDOWS_FILE_ID`, `GDRIVE_APK_FILE_ID` e as `BACKUP_*` | Configurações dos downloads e dos backups |

### Supabase: Project Settings → Edge Functions → Secrets

Chaves dos serviços externos: `STEAM_KEY`, `RETROACHIEVEMENTS_KEY`, `IGDB_CLIENT_ID`, `IGDB_CLIENT_SECRET`, `TMDB_KEY`, `DEEPL_API_KEY`, `STEAMGRIDDB_API_KEY`, `SIGHTENGINE_API_USER`, `SIGHTENGINE_API_SECRET`, `PUSH_WEBHOOK_SECRET` e as `VAPID_*`.

Se uma integração parar de funcionar (capas, Steam, Retro), a primeira suspeita é a chave dela ter vencido ou sido trocada no site do serviço.

### Cloudflare: Workers & Pages → batcavernaclt → Settings → Variables

`SUPABASE_PUBLISHABLE_KEY` é usada pela página pública da coleção. Sem ela, os links `/c/...` mostram "Coleção indisponível".

---

## 8. Quando algo quebra

| Problema | O que olhar |
| --- | --- |
| Teste vermelho no Pull Request | Clique em **Details** e leia a primeira linha com `Error` ou `AssertionError`. Ela diz qual teste falhou e o arquivo. Rode o mesmo teste no seu PC |
| Release do PC não saiu | Em **Actions → Release desktop Windows**, abra a execução com ✗. Causas comuns: esqueceu de trocar a versão em um dos 5 lugares, ou falta o arquivo `release-notes-X.txt` |
| Release do Android não saiu | Em **Actions → Android nativo**, confira se aumentou o `versionCode` e se existe o `release-notes-X.txt` |
| Site fora do ar ou desatualizado | No painel da Cloudflare, abra **Workers & Pages → batcavernaclt → Deployments**. Também aparece um comentário da Cloudflare em cada Pull Request |
| Erro 410 num arquivo novo do site | Faltou adicionar o caminho na lista `presentation` do `worker.js` |
| Login ou dados não carregam nos apps | No painel do Supabase, veja **Logs** e confira se o projeto não está pausado. No plano gratuito ele pausa depois de muitos dias sem uso; é só clicar em **Restore** |
| Capas ou Steam pararam | Chave do serviço vencida (seção 7). Veja os logs da função `native-api` ou `bright-api` no Supabase |
| Usuário relata erro | Os apps enviam relatos de erro para a tabela `clt_client_errors` no Supabase (*Table Editor*), guardados por 30 dias. No PC, a pessoa também pode mandar o arquivo gerado pelo botão **Exportar diagnóstico**, na seção "Diagnóstico e estabilidade" das Configurações |
| Fiz besteira e quero voltar | No Pull Request já mesclado, clique em **Revert**. Isso cria um novo Pull Request desfazendo tudo |

Documentos mais detalhados: [`RECOVERY.md`](RECOVERY.md) (recuperação e backups), [`DEVELOPMENT.md`](DEVELOPMENT.md), [`../desktop/README.md`](../desktop/README.md) e [`../android-native/README.md`](../android-native/README.md).

---

## 9. Como estudar

Uma ordem que funciona, do mais útil para este projeto ao menos usado:

1. **HTML e CSS** (2 a 4 semanas). Depois disso você já mexe no site e no visual das telas do PC.
2. **JavaScript básico** (4 a 6 semanas). Variáveis, funções, `if`, listas e eventos de clique. É a maior parte do programa do PC.
3. **Git e GitHub** (alguns dias). Branch, commit, Pull Request e merge.
4. **Java básico e Android Studio**, para o app do celular.
5. **SQL básico**: `SELECT`, `INSERT`, `UPDATE` e `WHERE`, para entender o banco.
6. **Rust**: só se precisar. É raro mexer.

Materiais gratuitos em português:
- **Curso em Vídeo** (Gustavo Guanabara, no YouTube): HTML5 e CSS3, JavaScript, Java e Git.
- **Rocketseat**: trilhas gratuitas de HTML, CSS e JavaScript.
- **MDN Web Docs** (developer.mozilla.org/pt-BR): consulta de qualquer coisa de HTML, CSS e JavaScript.

Dicas:
- Aprenda mexendo. Troque uma cor, rode com `npm run dev` e veja o que mudou. Isso ensina mais que só ler.
- Use os testes como rede de proteção. Se `npm test` passar, você provavelmente não quebrou nada.
- Peça a uma IA, como o GitHub Copilot no VS Code, para explicar um trecho de código que você não entendeu. Com este manual, você sabe em que arquivo procurar.
- Antes de mudanças grandes, faça uma pequena e publique. Pegar o jeito do fluxo de publicação é metade do trabalho.
