# Barganhe

Mod para **Minecraft 1.21.1 (NeoForge)**: converse por voz com os villagers e barganhe os preços. Argumente bem e o preço cai; irrite o villager e ele sobe.

## Instalação

1. Instale o NeoForge 21.1.x.
2. Coloque na pasta `mods` o [Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat) (versão NeoForge 1.21.1) e o `.jar` do Barganhe. O `.jar` pronto fica no branch [`build`](../../tree/build).
3. Abra o jogo uma vez e feche.
4. Crie uma chave gratuita em <https://aistudio.google.com/apikey> e cole em `config/barganhe-common.toml`, no campo `chave`. Em servidor, só o servidor precisa da chave.

Em servidor, o Simple Voice Chat usa a porta UDP 24454, que precisa estar liberada.

## Como jogar

1. Com a mão vazia, **Shift + clique direito** em um villager.
2. Fale no microfone (botão de falar do Simple Voice Chat).
3. O villager responde com voz e legenda.
4. Clique direito normal para abrir as trocas com o preço negociado.

Sem microfone: `/barganhe falar <texto>`.

## Regras (ajustáveis no config)

- Desconto máximo de 30% e aumento máximo de 50%.
- Cada fala muda o preço em no máximo 10%.

### Ameaças e assaltos (depende do que está na sua mão)

| Na mão | Ameaça | Assalto |
|---|---|---|
| Sem arma | recusa | recusa e chama o golem |
| Fraca (madeira, ouro) | recusa e chama o golem | recusa e chama o golem |
| Comum (pedra, ferro, arco, besta) | 50% de desconto, 35% de chance de chamar o golem | 50% de desconto, entrega metade e chama o golem |
| Forte (diamante, netherite, tridente, maça) | 50% de desconto | 50% de desconto, entrega tudo e chama o golem |

Os itens do assalto são um de cada troca em estoque, uma vez por dia. Sem golem por perto, um é criado (ele não larga ferro). Golems não atacam no criativo nem no modo pacífico.

- O microfone é ignorado enquanto o villager pensa ou fala.
- 5 falas por dia do jogo, por jogador e por villager. O acordo vale até o dia virar.
- O preço é o da primeira moeda da troca; trocas que custam 1 item não têm como baratear.

## Privacidade e limites

Durante uma conversa, sua voz é enviada ao Google (Gemini). No plano gratuito, o Google pode usar esse conteúdo para melhorar os produtos dele, e há limite de uso por minuto e por dia. Cada fala gasta até 2 pedidos (resposta e voz).

## Próximos passos

- Modo offline com respostas pré-definidas.
