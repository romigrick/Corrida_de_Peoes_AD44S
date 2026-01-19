# Relatório Completo do Projeto: Corrida de Peões

## Visão Geral do Projeto

O projeto "Corrida de Peões" é um jogo de tabuleiro multiplayer online, inspirado em jogos como Ludo ou Parcheesi, mas com um tabuleiro em formato serpenteante. O jogo suporta de 2 a 4 jogadores, onde cada jogador controla um peão que avança pelo tabuleiro rolando um dado. O objetivo é ser o primeiro a alcançar a casa final (35ª casa). O projeto é dividido em três componentes principais: **Servidor** (backend em Java), **Cliente** (aplicação console em Java) e **Interface Web** (frontend em React para visualização).

O jogo inclui mecânicas especiais, como casas que fazem o jogador avançar ou voltar posições, e é projetado para ser executado em rede, com o servidor gerenciando o estado do jogo e transmitindo atualizações para todos os clientes conectados.

## Arquitetura Geral

- **Servidor**: Gerencia o estado do jogo, conexões dos jogadores, lógica de jogo e comunicação via sockets TCP e WebSocket.
- **Cliente**: Aplicação console que permite aos jogadores se conectarem ao servidor, registrar-se e interagir com o jogo (rolar dado).
- **Interface Web**: Aplicação React que se conecta via WebSocket para visualizar o estado do jogo em tempo real, sem permitir interação direta (apenas visualização).
- **Comunicação**: Usa protocolos de socket para mensagens síncronas (TCP para clientes) e assíncronas (WebSocket para interface web).
- **Tecnologias**:
  - Backend: Java puro, com bibliotecas Java-WebSocket e SLF4J para WebSockets.
  - Frontend: React.js, HTML5 Canvas/SVG para renderização do tabuleiro.
  - Build: Maven para servidor, npm para interface.

## Funções do Servidor

O servidor é o coração do sistema, responsável por gerenciar conexões, estado do jogo e lógica de regras. Ele roda na porta 12345 para conexões TCP dos clientes e na porta 8080 para WebSockets da interface web. O servidor utiliza threads para lidar com múltiplas conexões simultaneamente, garantindo que o jogo possa ser jogado por vários jogadores ao mesmo tempo sem bloqueios.

### Classe Principal: `Servidor.java`
- **Inicialização**: Ao iniciar, cria uma instância de `EstadoJogo` para manter o estado global do jogo. Inicia o `WebSocketServidor` para permitir conexões da interface web. Em seguida, abre um `ServerSocket` na porta 12345 e entra em um loop aguardando conexões de jogadores (até 4). Cada conexão aceita cria um novo `GerenciadorDeClientes` em uma thread separada.
- **Registro de Jogadores**: Quando um cliente se conecta, o `GerenciadorDeClientes` processa a mensagem de registro. O servidor atribui uma cor única baseada na ordem de conexão (Vermelho para o primeiro, Azul para o segundo, etc.) e um ID único gerado com UUID. Se o jogo já estiver cheio (4 jogadores), o registro é rejeitado.
- **Iniciar Jogo**: O jogo só começa quando há pelo menos 2 jogadores registrados. Nesse momento, o status do jogo muda para "EM_ANDAMENTO", e mensagens são enviadas para todos: configuração do tabuleiro (número de casas) e lista inicial de jogadores.
- **Lógica de Turnos**: O servidor controla rigorosamente a vez dos jogadores. Apenas o jogador da vez pode rolar o dado. Ao receber "ROLAR_DADO", gera um número aleatório entre 1 e 6, avança a posição do jogador e verifica se caiu em uma casa especial. Se sim, aplica o efeito adicional (avançar ou voltar). Após a jogada, passa a vez para o próximo jogador e atualiza todos os clientes.
- **Casas Especiais**: Após cada avanço, consulta o `Tabuleiro` para ver se a nova posição tem um efeito. Por exemplo, se o jogador cai na casa 5, avança mais 5 casas imediatamente. Isso adiciona estratégia e imprevisibilidade ao jogo.
- **Fim de Jogo**: Após cada jogada, verifica se a posição do jogador é >= 35. Se sim, declara vitória, muda o status para "FINALIZADO" e notifica todos. O jogo para, mas o servidor continua rodando para possíveis novas partidas (embora reinício não esteja implementado).
- **Transmissão**: Todas as ações importantes geram mensagens broadcast para todos os clientes TCP e WebSocket. Exemplos: "INFO;Jogador X rolou 3 e foi para casa 8", "ATUALIZACAO_JOGO;nome:cor:pos;...". Isso mantém todos sincronizados em tempo real.
- **Gerenciamento de Conexões**: Se um cliente desconecta, o `GerenciadorDeClientes` remove o jogador do `EstadoJogo`, notifica os outros e atualiza o estado. O servidor continua funcionando mesmo com jogadores saindo.

### Gerenciador de Clientes: `GerenciadorDeClientes.java`
- **Conexão por Jogador**: Cada instância gerencia uma conexão TCP individual. Usa `DataInputStream` e `DataOutputStream` para comunicação síncrona. Executa em sua própria thread para não bloquear o servidor.
- **Registro**: A primeira mensagem recebida deve ser "REGISTRAR:nome". Se válida, registra no servidor e envia "BEM_VINDO;id;cor". Caso contrário, desconecta.
- **Processamento de Comandos**: Atualmente, só processa "ROLAR_DADO". Verifica se é a vez do jogador; se sim, chama `servidor.rolarDado(jogador)`. Futuramente, pode ser expandido para outros comandos.
- **Envio de Mensagens**: Responde diretamente ao cliente com mensagens personalizadas, como "SUA_VEZ" para notificar a vez, ou "INFO" para erros (ex.: "Não é sua vez").
- **Desconexão**: Em caso de erro ou fechamento, remove o jogador do jogo e fecha o socket. Trata exceções silenciosamente para evitar crashes.

### Servidor WebSocket: `WebSocketServidor.java`
- **Visualização**: Usa a biblioteca Java-WebSocket para conexões assíncronas na porta 8080. Permite espectadores (interface web) assistirem sem participar.
- **Mensagens Ignoradas**: Recebe mensagens da web (ex.: tentativas de jogar), mas as ignora, respondendo com "INFO;A interface web é apenas para visualização." Isso previne interferências.
- **Broadcast**: Quando o servidor principal envia mensagens, elas são retransmitidas para todos os WebSockets conectados via `broadcast()`.
- **Estado Inicial**: Ao conectar, envia o estado atual (configuração e jogadores) ou uma mensagem de aguardar, para que a interface carregue imediatamente.

### Estado do Jogo: `EstadoJogo.java`
- **Gerenciamento de Estado**: Centraliza o estado: lista de jogadores (sincronizada para threads), índice do jogador atual, e status do jogo. Status começa em "AGUARDANDO_JOGADORES", muda para "EM_ANDAMENTO" ao iniciar, e "FINALIZADO" ao vencer.
- **Jogadores**: Lista thread-safe (`Collections.synchronizedList`). Métodos para adicionar/remover jogadores, buscar por nome, etc.
- **Turnos**: `getJogadorDaVez()` retorna o jogador atual baseado no índice. `proximoJogador()` avança circularmente (0,1,2,0,...).
- **Serialização**: `getJogadoresComoString()` formata como "nome:cor:pos;nome:cor:pos;..." para transmissão eficiente.

### Tabuleiro: `Tabuleiro.java`
- **Estrutura**: Define um tabuleiro fixo com 35 casas. Embora não armazene posições físicas, fornece o número de casas e efeitos especiais.
- **Casas Especiais**: Mapa `HashMap<Integer, Integer>` com casas e efeitos. Positivo avança, negativo volta. Ex.: 5 -> +5, 19 -> -5. O método `getEfeitoCasaEspecial(int casa)` retorna 0 se normal.

### Jogador: `Jogador.java`
- **Atributos**: Cada jogador tem ID (UUID), nome, cor (string), e posição (int, inicia 0).
- **Ações**: `avancar(int casas)` adiciona ao atributo posição. Simples, mas usado pelo servidor para mover.

## Funções do Cliente

O cliente é uma aplicação console simples em Java que permite aos jogadores participarem do jogo.

### Classe Principal: `Cliente.java`
- **Conexão**: Conecta ao servidor via TCP (porta 12345, IP configurado como 192.168.10.100).
- **Registro**: Solicita nome do jogador e envia "REGISTRAR:nome".
- **Interação**: Loop que lê comandos do usuário ("rolar" para jogar, "sair" para desconectar).
- **Recepção de Mensagens**: Thread separada processa mensagens do servidor, exibindo estado do jogo, notificações e prompts.
- **Processamento de Mensagens**:
  - "BEM_VINDO": Confirma registro com cor.
  - "ATUALIZACAO_JOGO": Exibe lista de jogadores e posições.
  - "SUA_VEZ": Notifica que é a vez do jogador.
  - "INFO": Exibe mensagens gerais (ex.: rolagem de dado).
  - "FIM_DE_JOGO": Anuncia vencedor e encerra.

### Classe de Inicialização: `CorridaDePeoesCliente.java`
- **Main**: Instancia e executa o cliente, tratando exceções.

## Funções da Interface Web

A interface é uma aplicação React que visualiza o jogo em tempo real via WebSocket, sem permitir jogadas (apenas espectadores).

### Componente Principal: `App.js`
- **Conexão WebSocket**: Conecta a ws://localhost:8080, registra como "Viewer".
- **Estado**: Mantém estado do jogo (jogadores, mensagens, vencedor), tamanho do tabuleiro.
- **Processamento de Mensagens**: Similar ao cliente, mas sem comandos de envio; apenas recebe e atualiza UI.
- **Renderização**: Exibe título, área de jogo com tabuleiro e infos, popup de vencedor.

### Componente Tabuleiro: `Board.js`
- **Renderização SVG**: Desenha caminho serpenteante com 5 linhas, células numeradas 1-35.
- **Casas Especiais**: Destaque visual para casas com efeitos (avançar/voltar).
- **Tokens de Jogadores**: Renderiza peões coloridos nas posições, com animação de movimento (saltos entre casas).
- **Mapeamento**: Converte posição lógica em coordenadas SVG.

### Componente Info do Jogo: `GameInfo.js`
- **Lista de Jogadores**: Mostra nome, cor e posição de cada jogador.
- **Log de Mensagens**: Exibe histórico de eventos (rolagens, turnos, etc.).

### Componente Token do Jogador: `PlayerToken.js`
- **Visual**: Peão estilizado com gradiente de cor, sombra.
- **Animação**: Move suavemente entre posições com delays para simular saltos.

### Componente Popup de Vencedor: `WinnerPopup.js`
- **Notificação**: Modal com troféu, nome do vencedor e botão para reiniciar (recarrega página).

## Mecânicas do Jogo

- **Objetivo**: Alcançar a casa 35 primeiro.
- **Turnos**: Jogadores alternam, rolando dado (1-6) para avançar.
- **Casas Especiais**: Modificam posição imediatamente após rolagem.
- **Vencedor**: Primeiro a >= 35.
- **Limites**: 2-4 jogadores, jogo termina ao vencer.
- **Visualização**: Interface web mostra tudo em tempo real, mas não interage.

## Conclusão

O projeto implementa um jogo multiplayer completo com separação clara de responsabilidades: servidor gerencia lógica e estado, cliente permite participação ativa, interface web oferece visualização passiva. É escalável para mais jogadores ou recursos, mas atualmente focado em console e web para espectadores. Para executar, inicie o servidor, conecte clientes via console e acesse a interface web para assistir.
