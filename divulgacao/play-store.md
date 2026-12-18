# Ficha da Google Play

## Nome do app (até 30 caracteres)
BatCaverna dos CLTs

## Descrição curta (até 80 caracteres)
Jogos, filmes, séries e animes numa biblioteca só, com conquistas e amigos.

## Descrição completa

A BatCaverna junta tudo o que você joga e assiste num lugar só. Jogos, filmes, séries e animes ficam na mesma biblioteca, com capa, status, nota, horas jogadas e o episódio onde você parou.

Biblioteca
- Busque no catálogo e adicione com capa e dados prontos.
- Marque como jogando, zerado, platinado, assistindo, na fila ou abandonado.
- Crie listas suas ou junto com amigos.
- Escolha quantos cards por linha, o formato e o que aparece em cada um.

Conquistas
- Conecte a Steam para trazer conquistas e horas de jogo.
- Conecte o RetroAchievements para ver pontos e a sua coleção retrô.
- Ganhe nível, XP e medalhas por zerar, platinar e colecionar.

Amigos
- Veja quem está online e o que está jogando.
- Indique títulos e responda às indicações que receber.
- Converse, desafie amigos e vote no jogo do clube do mês.

Do seu jeito
- 16 temas, cada um com uma paisagem própria no fundo.
- Widgets na tela inicial com o jogo do momento, ritmo e amigos.
- A mesma conta no PC (Windows) e no celular.
- Estatísticas do ano e retrospectiva em dezembro, pronta para salvar como imagem.

Grátis, sem anúncios e sem assinatura. Quem quiser ajudar a manter o projeto pode apoiar pelo Ko-fi (ko-fi.com/elvash).

## Categoria
Entretenimento

## Política de privacidade
https://batcavernaclt.gamersclt.workers.dev/privacidade

Exclusão de conta (campo "URL para exclusão de conta" da Play Console): https://batcavernaclt.gamersclt.workers.dev/privacidade#excluir-conta

## Imagens
- Ícone 512×512: `desktop/src-tauri/icons/icon.png`
- Imagem de destaque 1024×500: `divulgacao/feature-graphic-1024x500.png`
- Capturas do celular (de 2 a 8, retrato): prontas em `divulgacao/android/` (login, início, biblioteca, conquistas, perfil, feed, widgets e amigos), feitas com dados de demonstração.

## O que conferir antes de enviar
- Segurança dos dados: o app guarda e-mail, nome de perfil, foto, biblioteca, mensagens entre amigos e, se a pessoa conectar, os dados da Steam e do RetroAchievements. Nada é vendido nem usado para anúncio.
- Classificação indicativa: o app tem chat entre amigos e capas que podem ser marcadas como adultas (escondidas por padrão).
- Conta de teste para a revisão do Google: crie uma só para isso.

## Como publicar
1. Crie a conta de desenvolvedor em play.google.com/console (taxa única de 25 dólares).
2. Crie o app com o nome "BatCaverna" e escolha "Gratuito".
3. Em cada versão do Android no GitHub (`android-vX.Y.Z`), baixe o arquivo `BatCaverna-X.Y.Z-play.aab`. Esse é o pacote da loja: não tem o atualizador próprio do APK, porque a Play Store cuida das atualizações.
4. Em "Integridade do app" › "Assinatura do app", escolha usar a chave que o projeto já tem (a mesma do APK, guardada nos segredos do GitHub) em vez de deixar a Google gerar uma nova. Assim o app da loja e o APK do site têm a mesma assinatura. O `.aab` já vem assinado com essa chave.
5. Envie primeiro para "Teste interno", confira no celular e depois promova para produção.
6. Preencha "Segurança dos dados", "Classificação do conteúdo" e as URLs de privacidade e de exclusão de conta acima.

O APK do site continua existindo para quem já usa. Com a mesma chave (passo 4), quem instalou pelo APK pode instalar a versão da loja por cima sem perder o login.
