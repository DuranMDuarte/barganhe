# Changelog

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
