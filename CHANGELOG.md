# Changelog

## [0.19.0]

- Rotinas no horário de trabalho: fazendeiros colhem, replantam e plantam; pescadores pescam; pastores tosquiam; os demais alternam entre o ofício e uma barraca de vendas perto do sino, mostrando as mercadorias.
- Barracas são reconhecidas pelos blocos (teto de lã ou tapete sobre cercas), inclusive as construídas pelo jogador.
- Opção `geral.rotinas` (menu, aba Geral); `/barganhe diagnostico` mostra quantas barracas foram achadas.

## [0.18.0]

- Modo `ia_mais`: quase tudo é escrito pela IA; só o "oi", a despedida, o "hmmm" e os gritos de invasão vêm gravados.
- Modo `ia_total`: nenhuma fala pronta (saudação, venda, agressão, invasão e resultados do fiado também são da IA). Gasta mais Gemini e Fish Audio. Na invasão há menos gritos.

## [0.17.0] - 2026-12-28

### Adicionado

- Invasão: cochichos pedindo silêncio e torcida a cada invasor abatido.
- Novos assuntos no modo offline: clima, seu dia, trabalho, novidades, lugar, amizade e perguntas sem resposta.
- Mais jeitos de pedir desconto, cumprimentar, perguntar preço e se despedir.
- Gravações das 102 falas da 0.16.0 dentro do `.jar`.

### Mudado

- Invasão: a gritaria dura só o começo, depois os villagers ficam quase calados; sem balões de texto.
- O reconhecimento considera outras hipóteses do que foi dito e palavras erradas por uma letra.
- Sem como gerar voz, só são sorteadas falas gravadas.
- Se a IA falhar ou só ouvir ruído depois do "hmmm", o villager pede para repetir em vez de ficar calado.

## [0.16.0] - 2026-12-27

### Adicionado

- Invasão: os villagers perto dos jogadores gritam (voz e balão), não conversam e comemoram a vitória.
- O villager pergunta se o jogador quer comprar; se a resposta for não, ele se afasta.
- Matar saqueadores (e outros illagers) aumenta a honra (`honra.ganho_saqueador`, teto diário
  `honra.limite_saqueador_dia`).
- Sotaques mais fortes: bordões antes e depois das falas e falas inteiras de cada região.
- Gravações das 127 falas da 0.15.0 dentro do `.jar`.

### Mudado

- Um bordão ou xingamento ainda sem gravação não deixa mais a frase inteira muda.

## [0.15.0] - 2026-12-27

### Adicionado

- Respostas prontas para "por que está xingando/nervoso?", pedidos de desculpas, cantadas e perguntas
  pessoais (se é gay, casado, idade, nariz, piada, esmeraldas, medo, golem, onde mora e outras).
- "Hmmm" enquanto o villager pensa na resposta da IA.
- `/barganhe regravar <trecho>`: mostra e, com `confirmar`, grava de novo só as falas escolhidas.
- Mais xingamentos e falas irritadas.

### Mudado

- Honra baixa xinga no máximo uma em cada três falas, e nenhuma fala ou xingamento se repete logo em seguida.
- Fechar a tela de trocas não encerra mais a conversa.

### Corrigido

- `/barganhe gravar` não cobra de novo as falas que já vêm no `.jar`.

## [0.14.0] - 2026-12-27

### Adicionado

- As 347 falas pré-prontas gravadas com a voz de villager agora vêm dentro do `.jar`: o modo offline fala
  com essa voz sem internet e sem chave.

## [0.13.0] - 2026-12-27

### Adicionado

- `/barganhe gravar`: gera no Fish Audio todas as falas pré-prontas, um WAV por fala.
- O mod toca essas gravações (da pasta `config/barganhe/gravacoes` ou de dentro do `.jar`).

## [0.12.0] - 2026-12-27

### Adicionado

- Palavrões com honra baixa ou depois de agressão ou assalto (opção `palavroes`).
- Abrir as trocas inicia a conversa (opção `conversar_ao_trocar`); o preço muda com a tela aberta.
- Frase ao concluir uma troca, encerrando a conversa.
- Chamar de amigo, patrão, chefe etc. aumenta a chance de desconto.
- Na taiga e na neve, dá para fingir ser da região.
- Vendas também por ferro, ouro e pepitas de ouro (opção `outras_moedas`).

## [0.11.0] - 2026-12-27

### Adicionado

- Legendas na barra de ação, junto com a voz (opção `legendas`, ligada).
- Opção `mostrar_origem`: o chat diz se a fala é da IA ou pré-pronta.

### Mudado

- Três pontos sobre o villager enquanto ele pensa, no lugar da mensagem na barra de ação.
- A conversa começa com um "oi" curto; se você ficar calado, ele puxa assunto.
- A fala aparece no chat quando a voz começa.

## [0.10.0] - 2026-12-26

### Mudado

- Ameaça: o villager peita o jogador, nunca dá desconto e não chama o golem.
- Assalto: nunca dá desconto. O villager corre, ou entrega tudo e corre (a arma define a chance).

### Removido

- Opções `desconto_por_ameaca`, `chance_golem_ameaca` e `chance_ceder_ameaca`.

## [0.9.2] - 2026-12-26

### Adicionado

- Falas próprias para villagers desempregados e bobos, sem assunto de vendas.
- Comando `/barganhe diagnostico`.

### Corrigido

- Com o chat limpo e sem voz, a resposta aparece num balão sobre o villager (antes não aparecia).
- Áudio sem palavras reconhecidas agora recebe um "não entendi".
- O microfone não fica mais ignorado por até 20 s enquanto a voz é gerada.
- Conversa neutra não gasta mais as falas de barganha do dia.
- Versão mostrada na lista de mods.

## [0.9.1] - 2026-12-26

### Adicionado

- Opção **Chat limpo** (`geral.chat_limpo`): nada do mod vai para o chat; "Conversa iniciada", "Conversa finalizada" e "O villager está pensando" aparecem na barra de ação.

## [0.9.0] - 2026-12-26

### Adicionado

- Modo offline: reconhecimento de voz no computador e interpretação por palavras, sem IA.
- Modo `auto`, que passa para o offline se a IA falhar.
- Muito mais falas prontas, com novos assuntos e cumprimentos por profissão; a IA também as usa.

### Alterado

- Nomes das mercadorias do fiado aparecem no idioma do jogador.

## [0.8.0] - 2026-12-26

### Adicionado

- Fiado pedido e pago por voz, com escolha da mercadoria, prazo e perda de honra por atraso.
- Falas prontas com áudio guardado em disco; saudação e despedida faladas.
- Teto diário para os ganhos de honra.
- Aviso no chat quando o Fish Audio falha, com a voz do Gemini de reserva.

### Corrigido

- Menu editável pelo dono do mundo singleplayer mesmo sem cheats.
- Fiado não usa mais trocas de compra e cobra os dois itens da troca.
- Sons de honra substituídos por sons próprios.

### Removido

- Comandos `/barganhe fiado` e `/barganhe pagar`.

## [0.7.0] - 2026-12-26

### Adicionado

- **Honra ao bater em villager:** golpes que não matam um villager tiram honra (padrão: -5, configurável em `honra.perda_bater`). O golpe também encerra conversa/troca e pode fazer o villager fugir.
- **Villager foge após ataque:** ao ser atacado, o villager tem chance (padrão: 80%, `barganha.chance_fuga_ataque`) de entrar em pânico e correr para longe do jogador.
- **Ceder à ameaça:** ameaças com arma fraca ou sem arma agora têm chance de fazer o villager ceder (padrão: 65%, `barganha.chance_ceder_ameaca`); armas comuns e fortes continuam sempre cedendo.
- **Honra ao matar monstros perto de villagers:** matar monstros hostis em até 16 blocos de um villager dá honra (padrão: +2, configurável em `honra.ganho_matar_monstro`).
- **Xingamentos:** villagers xingam o jogador quando são ofendidos na conversa ou quando a honra está baixa (Desonrado ou Fora da lei), com insultos leves e regionais, sem preconceito ou ameaças reais.
- **Sons de honra:** notificações de ganho e perda de honra tocam os sons RDR2 `high-honor` e `low-honor`, empacotados no mod.
- **Honra por trocas:** concluir uma troca normal com um villager aumenta um pouco a honra (padrão: +2, configurável em `honra.ganho_troca`).
- **Hostilidade por honra baixa:** com honra menor ou igual ao limite (padrão: -60, configurável em `honra.limiar_hostil`):
  - Villagers próximos entram em pânico e fogem do jogador, mesmo dormindo ou no meio de uma troca.
  - Os villagers alertam os golems de ferro próximos (ou um é criado) imediatamente, e eles passam a atacar o jogador.
  - O jogador não consegue abrir trocas nem conversar com villagers enquanto estiver nesse nível de honra.
  - Conversas ativas são encerradas quando a honra fica baixa.

### Alterado

- Chance padrão de chamar o golem ao ameaçar com arma comum subiu de 35% para 50% (`barganha.chance_golem_ameaca`).
- Aba Barganha ganhou os campos de chance de ceder à ameaça e de fugir após ataque.
- Aba Honra ganhou os campos de honra por troca e limiar de hostilidade; ajuste no espaçamento das linhas do menu.
- Documentação e versão do mod atualizadas para `0.7.0`.

## [0.6.0] - 2026-12-26

### Adicionado

- **Sons de honra:** notificações de ganho e perda de honra tocam os sons RDR2 `high-honor` e `low-honor`, empacotados no mod.
- **Honra por trocas:** concluir uma troca normal com um villager aumenta um pouco a honra (padrão: +2, configurável em `honra.ganho_troca`).
- **Hostilidade por honra baixa:** com honra menor ou igual ao limite (padrão: -60, configurável em `honra.limiar_hostil`):
  - Villagers próximos entram em pânico e fogem do jogador, mesmo dormindo ou no meio de uma troca.
  - Os villagers alertam os golems de ferro próximos (ou um é criado) imediatamente, e eles passam a atacar o jogador.
  - O jogador não consegue abrir trocas nem conversar com villagers enquanto estiver nesse nível de honra.
  - Conversas ativas são encerradas quando a honra fica baixa.

### Alterado

- Aba Honra do menu de configurações ganhou os campos de honra por troca e limiar de hostilidade.
- Ajuste no espaçamento das linhas do menu de configurações para caber as novas opções.
- Documentação e versão do mod atualizadas para `0.6.0`.

## [0.5.0] - 2026-12-26

### Adicionado

- **Sotaques regionais por bioma:** cada villager fala conforme a região onde está, usando expressões típicas da vila:
  - Vila da Selva: Arrecho, Égua, Carapanã, De bubuia, De rocha, Égua mana, Tedoidé, Marrapaz, Armaria.
  - Vila do Deserto: Caba de peia, Oxente, Barril, Meu rei, Mangar, Arriégua, Éguas, Esparroso, Aziado, Abibolado, Oxe, Aperreado, Visse?, Botar catinga, Abestado, Eita preula, Voti.
  - Vila da Savana: Balão, Pegar o beco, Rensga, Bão demais da conta, Carcá, Bocó de fivela, Agora quando?, Alas, Dar um pião, Goma.
  - Vila das Planícies: Pocar, Gastura, Uai, Trem, Sô, Caô, Mermão, Já é, Mano, Rolê, Padoca.
  - Vila da Taiga: Piá, Baita, Tchê, Bah, Capaz, Égua, Tanso.
- **Vilas da Taiga e de neve hostis a forasteiros:** ficam mais secas, desconfiadas e duras no atendimento, dificultam descontos (×0,75), agravam ofensas (×1,25) e recusam fiado.

### Alterado

- Contexto da IA e regras de barganha passam a considerar o bioma do villager (Selva, Deserto, Savana, Planícies, Taiga/neve).
- Documentação atualizada com os dialetos regionais e as regras de hostilidade.
- Versão do mod atualizada para `0.5.0`.

## [0.4.0] - 2026-12-26

### Adicionado

- **Menu de configurações no jogo** com abas Geral, Barganha, Voz e Honra, acessível pela lista de mods, pela tecla `K` (configurável) e pelo comando `/barganhe config`.
  - Alterações restritas a operadores (permissão nível 2); demais jogadores veem em modo somente leitura.
  - Sincronização cliente/servidor via payloads NeoForge; chaves de API nunca são devolvidas ao cliente e ficam somente no servidor.
  - Botão para limpar chaves salvas.
- **Voz via Fish Audio** usando `POST https://api.fish.audio/v1/tts`, modelo `s2.1-pro`, voz `f187d692f3084983b2ba767e5eecaecd` e saída WAV 24 kHz.
  - Chave configurável em `voz.fish.chave` ou pela variável de ambiente `FISH_API_KEY`.
  - Fallback para a voz do Gemini quando o Fish Audio está sem chave.
  - Provedor de voz configurável: `fish`, `gemini` ou `nenhum`.
- **Sistema de honra** (`-100` a `100`) com níveis Fora da lei, Desonrado, Neutro, Respeitado e Herói.
  - Honra baixa reduz descontos, agrava ofensas e deixa os villagers mais grossos.
  - Honra alta deixa os villagers simpáticos e permite fiado.
  - Ganho de honra ao pagar fiado e ao derrotar invasores durante raids; perda ao ameaçar, assaltar ou matar villagers.
  - Honra persistida no jogador e mantida após morte/respawn.
- **Fiado** para jogadores com honra suficiente durante uma conversa ativa:
  - `/barganhe fiado` entrega uma troca em estoque e registra a dívida no villager.
  - `/barganhe pagar` quita a dívida com os itens do inventário e aumenta a honra.
- **Comandos novos:** `/barganhe fiado`, `/barganhe pagar`, `/barganhe honra`, `/barganhe honra definir <valor>` (operador) e `/barganhe config`.
- **Notificações HUD** no estilo GTA/RDR2 para cada mudança de honra: painel deslizante com estrela dourada (`+`) ou caveira vermelha (`-`), motivo, honra/nível atual e destaque ao mudar de nível.
- Novas opções de configuração em `voz.*`, `voz.fish.*` e `honra.*`.
- Arquivos de idioma `pt_br` e `en_us` para a tecla de atalho.

### Alterado

- Regras de barganha agora aplicam os multiplicadores de honra aos preços (mantendo compatibilidade da API existente).
- Prompt do villager inclui comportamento e instrução de fiado conforme a honra do jogador.
- Saudações da conversa informam quando a voz é enviada ao Fish Audio.
- Documentação (README) atualizada com menu, Fish Audio, honra, fiado, comandos e privacidade.
- Versão do mod atualizada para `0.4.0`.

## [0.3.0]

- Ameaças e assaltos passam a depender da arma na mão.
- Villager pode chamar o golem de ferro conforme a arma e a chance configurada.
- Golem criado pelo mod não larga ferro.

## [0.2.0]

- Filtro de silêncio e eco no microfone.
- Correções de desconto, ameaça e assalto.

## [0.1.0]

- Lançamento inicial: conversa por voz com villagers e barganha de preços via Gemini.
