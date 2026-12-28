# Barganhe

Mod para **Minecraft 1.21.1 (NeoForge)**: converse por voz com os villagers e barganhe os preços. Argumente bem e o preço cai; irrite o villager e ele sobe. Seu comportamento também mexe na sua **honra**: villagers de bem oferecem fiado e tratam você bem, enquanto fora da lei pagam caro e desconfiam de tudo.

Veja as novidades da versão em [CHANGELOG.md](CHANGELOG.md).

## Instalação

1. Instale o NeoForge 21.1.x.
2. Coloque na pasta `mods` o [Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat) (versão NeoForge 1.21.1) e o `.jar` do Barganhe. O `.jar` pronto fica no branch [`build`](../../tree/build).
3. Abra o jogo uma vez e feche.
4. Configure as chaves (veja abaixo). Em servidor, só o servidor precisa delas.

Em servidor, o Simple Voice Chat usa a porta UDP 24454, que precisa estar liberada.

### Chaves de API

- **Gemini (obrigatória para conversar):** crie uma chave gratuita em <https://aistudio.google.com/apikey>. Ela ouve e responde pelo villager. Pode ir em `gemini.chave` no `config/barganhe-common.toml` ou na variável de ambiente `GEMINI_API_KEY`.
- **Fish Audio (voz, padrão):** crie uma chave em <https://fish.audio>. Pode ir em `voz.fish.chave` ou na variável de ambiente `FISH_API_KEY`. O padrão já usa o modelo `s2.1-pro` e a voz `f187d692f3084983b2ba767e5eecaecd`; se a chave do Fish faltar, o mod usa a voz do Gemini como reserva.

As chaves nunca são enviadas aos clientes nem aparecem no menu in-game; ficam somente no servidor (ou no seu próprio arquivo de configuração). Não compartilhe o `barganhe-common.toml`.

## Rotinas dos villagers

No horário de trabalho do jogo, fazendeiros cuidam da lavoura perto da composteira (precisa de `mobGriefing` ligado), pescadores pescam na água perto do barril, pastores tosquiam e os outros alternam entre o ofício e uma barraca de vendas a até 24 blocos do sino. A pesca é só encenação. Conversa, troca, sono, invasão e fuga interrompem a rotina. Desligue em `geral.rotinas`.

## Se o villager não responder

Digite `/barganhe diagnostico`: ele mostra o modo em uso, o estado do reconhecimento offline, se alguma frase do microfone chegou, o que foi entendido e quais chaves existem.

## Chat limpo

Em **Geral → Chat limpo** (`geral.chat_limpo`), o mod não escreve nada no chat (nem legendas). Só "Conversa iniciada", "Conversa finalizada" e "O villager está pensando" aparecem na barra de ação. Respostas a comandos `/barganhe` continuam no chat.

## Modo offline

O villager funciona **sem IA**: entende sua voz no próprio computador (reconhecimento Vosk em português) e responde com falas prontas.

- Em `geral.modo` (menu, aba Geral): `auto` (padrão) usa a IA se houver chave do Gemini e, se ela falhar, responde offline; `offline` nunca chama a IA; `ia` só IA, ainda com falas prontas para economizar; `ia_mais` quase tudo escrito pela IA (só "oi", despedida, "hmmm" e gritos de invasão são gravados); `ia_total` 100% IA, sem nenhuma fala pronta (salvo se a IA falhar). Os dois últimos gastam mais Gemini e Fish Audio e ignoram `voz.falas_prontas`.
- No primeiro uso o mod baixa o modelo de voz (cerca de 31 MB) de alphacephei.com para `config/barganhe/vosk`.
- Offline ele entende pedidos de desconto, elogios, argumento de quantidade, histórias tristes, reclamação de preço, insultos, ameaças, assaltos, fiado, pagamento, cumprimentos e despedidas. Conversa livre só com a IA.
- Voz: se houver chave do Fish Audio ou do Gemini, o áudio de cada fala pronta é gerado uma vez e guardado. Com `offline.gerar_voz = false`, ou sem chave, só toca o que já está guardado; o resto sai como legenda.

## Menu de configurações no jogo

Abra de qualquer uma destas formas:

- Botão de configuração do Barganhe na **lista de mods** do NeoForge.
- Tecla **K** (pode ser trocada em Controles; padrão `K`).
- Comando `/barganhe config` (abre o menu em quem executou, se estiver conectado a um servidor com o mod).

O menu tem abas **Geral**, **Barganha**, **Voz** e **Honra** e cobre todas as opções do mod. Só **operadores** (permissão nível 2, ou o jogador no singleplayer) podem alterar e salvar; os demais veem os valores em modo somente leitura. Editar o menu altera o `barganhe-common.toml` do servidor na hora.

## Como jogar

1. Com a mão vazia, **Shift + clique direito** em um villager.
2. Fale no microfone (botão de falar do Simple Voice Chat) ou use `/barganhe falar <texto>`.
3. O villager responde com voz e legenda.
4. Clique direito normal para abrir as trocas com o preço negociado.

### Comandos

| Comando | O que faz |
|---|---|
| `/barganhe falar <texto>` | Fala com o villager em conversa ativa, sem microfone. |
| `/barganhe honra` | Mostra sua honra e seu nível. |
| `/barganhe honra definir <valor>` | Define sua honra de -100 a 100 (somente operador). |
| `/barganhe config` | Abre o menu de configurações. |

## Sotaques regionais e hostilidade

O villager escolhe o dialeto conforme o bioma onde está:

| Região | Exemplos de expressões |
|---|---|
| Vila da Selva | Arrecho, Égua, Carapanã, De bubuia, De rocha, Égua mana, Tedoidé, Marrapaz, Armaria |
| Vila do Deserto | Caba de peia, Oxente, Barril, Meu rei, Mangar, Arriégua, Éguas, Esparroso, Aziado, Abibolado, Oxe, Aperreado, Visse?, Botar catinga, Abestado, Eita preula, Voti |
| Vila da Savana | Balão, Pegar o beco, Rensga, Bão demais da conta, Carcá, Bocó de fivela, Agora quando?, Alas, Dar um pião, Goma |
| Vila das Planícies | Pocar, Gastura, Uai, Trem, Sô, Caô, Mermão, Já é, Mano, Rolê, Padoca |
| Vila da Taiga | Piá, Baita, Tchê, Bah, Capaz, Égua, Tanso |

As **vilas da Taiga e de neve** são fechadas e hostis com forasteiros: o villager fica mais seco e desconfiado, os descontos rendem menos (×0,75), as ofensas pesam mais (×1,25) e ele **nunca dá fiado**, independentemente da sua honra.

## Honra

A honra vai de **-100 a 100** e aparece na tabela de níveis abaixo.

| Honra | Nível | Descontos por fala | Ofensas/irritação | Pode pedir fiado |
|---|---|---|---|---|
| -100 a -60 | Fora da lei | ×0,5 | ×1,5 | não |
| -59 a -20 | Desonrado | ×0,7 | ×1,25 | não |
| -19 a 19 | Neutro | ×1,0 | ×1,0 | não |
| 20 a 59 | Respeitado | ×1,0 | ×0,75 | sim (padrão: 40+) |
| 60 a 100 | Herói | ×1,0 | ×0,5 | sim |

- Honra baixa deixa o villager mais grosso no tom das respostas, dificulta descontos e agrava ofensas. Honra alta deixa o villager simpático, tolerante e disposto a fiar. Villagers também **xingam** quando são ofendidos na conversa ou quando sua honra está baixa (Desonrado ou Fora da lei).
- **Ganha honra:** fazer trocas normais com villagers (+2), pagar um fiado (+10), matar monstros a até 16 blocos de um villager (+2), matar invasores durante uma raid ativa perto da vila (+5).
- **Perde honra:** bater em um villager sem matá-lo (-5), ameaçar um villager (-8), assaltar (-25), matar um villager (-40).
- **Honra muito baixa** (padrão: -60 ou menos): os villagers próximos entram em pânico e fogem de você, alertam os golems de ferro (que passam a te atacar), xingam você e recusam trocas e conversas.
- Os ganhos têm teto por dia do jogo: trocas +6, monstros +10, raids +30 e um fiado pago.
- A honra fica salva no jogador e é mantida ao morrer e ao voltar do End.
- Tudo isso pode ser ajustado no config (parte na aba **Honra** e na aba **Barganha**, no menu do mod).

### Fiado

O fiado é pedido e pago **por voz**, na conversa (exige honra 40+; as vilas da Taiga/neve não fiam para forasteiros):

1. Diga algo como "me vende um pão fiado?". Se não disser o item e houver mais de um, ele pergunta qual. Só entram mercadorias que ele vende.
2. Você fica devendo o custo da troca (os dois itens, quando houver), com o preço negociado, e tem 3 dias do jogo para pagar.
3. Volte com os itens e diga "vim pagar o fiado".

Atrasar custa 15 de honra, uma vez, cobrada quando você passa perto ou conversa com o villager, e ele não dá desconto até receber. Só existe uma dívida por villager.

### Durante a conversa

- O villager só diz um "oi" curto no começo; se você ficar calado por alguns segundos, ele puxa assunto.
- Três pontos sobre a cabeça dele mostram que está pensando.
- A legenda aparece na barra de ação junto com a voz (`geral.legendas`).
- `geral.mostrar_origem = true` marca no chat se a fala é da IA ou pré-pronta.

### Truques de barganha

- Chame o villager de amigo, patrão, chefe, parceiro ou campeão.
- Taiga e neve: diga "sou gaúcho" ou use duas expressões locais ("bah", "tchê", "piá", "guri", "barbaridade"). Ele deixa de te tratar como forasteiro naquele dia. Soltar "uai" ou "oxente" entrega a farsa.
- Cada venda aparece também em outra moeda: 1 esmeralda = 27 pepitas de ouro (preços de até 2), 4 barras de ferro (até 16) ou 3 barras de ouro (até 21).

### Gravar as falas com a voz de villager

1. Coloque a chave do Fish Audio no menu (tecla K, aba Voz).
2. `/barganhe gravar` mostra quantas falas novas faltam (as que já vêm no `.jar` não contam) e o custo;
   `/barganhe gravar confirmar` grava.
3. `/barganhe regravar <trecho>` mostra as falas que contêm o trecho; `/barganhe regravar confirmar <trecho>`
   grava de novo só essas. Vários trechos podem ser separados por `;`.
4. Os arquivos ficam em `config/barganhe/gravacoes`, com o nome da fala, valem mais que os do `.jar` e já são
   usados no jogo. Para irem dentro do mod, coloque-os em `src/main/resources/assets/barganhe/falas/` e compile.

Fechar a tela de trocas não encerra a conversa; para encerrar, use Shift + clique direito, diga tchau ou se afaste.

### Falas prontas

Nas situações previsíveis (cumprimento, pedido simples, ameaça, assalto, fiado, pagamento, despedida) o villager usa falas prontas. O áudio de cada uma é gerado uma vez e guardado em `config/barganhe/falas`, o que economiza voz. O Gemini ainda é chamado a cada fala sua, para ouvir e entender. Para desligar: `voz.falas_prontas = false`.

### Notificações na tela

Cada mudança de honra mostra um aviso no canto superior direito no estilo GTA/RDR2: painel deslizante com ícone de **estrela dourada** (`+`) para ganho ou **caveira vermelha** (`-`) para perda, o motivo e a honra/nível atual. Quando você muda de nível, o aviso destaca o novo nível. Ganhos tocam o som `high_honor.ogg` e perdas tocam `low_honor.ogg` (sons próprios do mod).

## Regras da barganha (ajustáveis no config/menu)

- Desconto máximo de 30% e aumento máximo de 50%.
- Cada fala muda o preço em no máximo 10% (modificado pelos multiplicadores de honra).
- **Ameaça:** o villager peita. Nunca dá desconto, não importa a arma.
- **Assalto:** nunca dá desconto. O villager corre até um golem de ferro, que passa a te atacar. Antes de correr, ele pode entregar tudo, conforme a sua arma:

| Na mão | Chance de entregar tudo e correr | Senão |
|---|---|---|
| Sem arma | 0% | só corre |
| Fraca (madeira, ouro) | 25% | só corre |
| Comum (pedra, ferro, arco, besta) | 60% | só corre |
| Forte (diamante, netherite, tridente, maça) | 90% | só corre |

Ao ser atacado por um jogador, o villager tem 80% de chance de entrar em pânico e correr para longe, e a conversa ou troca em andamento é encerrada. Os itens do assalto são um de cada troca em estoque, uma vez por dia. Sem golem por perto, um é criado (ele não larga ferro). Golems não atacam no criativo nem no modo pacífico.

- O microfone é ignorado enquanto o villager pensa ou fala.
- 5 falas por dia do jogo, por jogador e por villager. O acordo vale até o dia virar.
- O preço é o da primeira moeda da troca; trocas que custam 1 item não têm como baratear.

## Configuração (novas opções)

Além das opções antigas de `gemini.*`, `barganha.*` e `microfone.*`:

```toml
[barganha]
chance_fuga_ataque = 80

[voz]
provedor = "fish"          # fish, gemini ou nenhum

[voz.fish]
chave = ""                 # ou variável FISH_API_KEY
modelo = "s2.1-pro"
voz = "f187d692f3084983b2ba767e5eecaecd"
idioma = "pt"
latencia = "balanced"      # low, balanced ou normal

[honra]
ativada = true
minima_fiado = 40
ganho_raid = 5
ganho_pagar_fiado = 10
ganho_troca = 2
ganho_matar_monstro = 2
limiar_hostil = -60
perda_bater = 5
perda_ameaca = 8
perda_assalto = 25
perda_matar_villager = 40
```

## Privacidade e limites

Durante uma conversa, sua voz é enviada ao Google (Gemini). A resposta escrita do villager é enviada ao Google (Gemini) para gerar voz e, quando o provedor é `fish`, também ao Fish Audio para gerar a voz. No plano gratuito do Gemini, o Google pode usar esse conteúdo para melhorar os produtos dele, e há limite de uso por minuto e por dia.

## Próximos passos

- Melhorar o que o modo offline entende.
