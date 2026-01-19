import React, { useCallback, useEffect, useRef, useState } from 'react';
import './App.css';
import Board from './components/Board';
import GameInfo from './components/GameInfo';
import Login from './components/Login';
import WinnerPopup from './components/WinnerPopup';
import { usePrevious } from './hooks/usePrevious';

const WEBSOCKET_URL = 'ws://192.168.10.100:8080';
const DICE_ROLL_ANIMATION_DURATION = 1500;

function App() {
  const [isConnected, setIsConnected] = useState(false);
  const [gameState, setGameState] = useState({ jogadores: [], status: 'AGUARDANDO' });
  const [nextGameState, setNextGameState] = useState(null); // Armazena o próximo estado para sincronia
  const [messages, setMessages] = useState([]);
  const [player, setPlayer] = useState(null);
  const [isMyTurn, setIsMyTurn] = useState(false);
  const [diceValue, setDiceValue] = useState(6);
  const [isRolling, setIsRolling] = useState(false);
  const [winner, setWinner] = useState(null);

  const prevGameState = usePrevious(gameState);
  const ws = useRef(null);

  // Aplica o estado do jogo guardado quando a animação do dado termina
  useEffect(() => {
    if (!isRolling && nextGameState) {
      setGameState(nextGameState);
      setNextGameState(null); // Limpa o estado temporário
    }
  }, [isRolling, nextGameState]);

  const processMessage = useCallback((rawMessage) => {
    const [command, ...args] = rawMessage.split(';');
    const payload = args.join(';');

    switch (command) {
      case 'BEM_VINDO':
        setPlayer(prev => ({ ...prev, id: payload.split(';')[0], cor: payload.split(';')[1] }));
        break;
      case 'ATUALIZACAO_JOGO':
        if (payload === '') {
          setNextGameState(prev => ({ ...prev, jogadores: [] }));
          break;
        }
        const playersData = payload.split(';').map(p => {
          const [nome, cor, posicao] = p.split(':');
          if (nome && cor && posicao !== undefined) {
            return { nome, cor, posicao: parseInt(posicao, 10) };
          }
          return null;
        }).filter(Boolean);
        // Guarda o novo estado em vez de aplicá-lo diretamente
        setNextGameState(prev => ({ ...prev, jogadores: playersData }));
        break;
      case 'INFO':
        const match = payload.match(/rolou (\d+)/);
        if (match && match[1]) {
          const finalValue = parseInt(match[1], 10);
          setDiceValue(finalValue);
        }
        setMessages(prev => [payload, ...prev]);
        break;
      case 'SUA_VEZ':
        setIsMyTurn(true);
        setMessages(prev => ["É a sua vez de jogar!", ...prev]);
        break;
      case 'FIM_DE_JOGO':
        setWinner(payload);
        setIsMyTurn(false);
        break;
      default:
        break;
    }
  }, []);

  const connect = useCallback((name) => {
    if (ws.current) ws.current.close();
    
    ws.current = new WebSocket(WEBSOCKET_URL);
    ws.current.onopen = () => {
      setIsConnected(true);
      ws.current.send(`REGISTRAR:${name}`);
    };
    ws.current.onmessage = (event) => processMessage(event.data);
    ws.current.onclose = () => setIsConnected(false);
  }, [processMessage]);

  const handleLogin = (name) => {
    setPlayer({ nome: name });
    connect(name);
  };

  const handleRollDice = () => {
    if (isMyTurn && !isRolling) {
      setIsRolling(true);
      ws.current.send('ROLAR_DADO');
      setIsMyTurn(false);

      setTimeout(() => {
        setIsRolling(false);
      }, DICE_ROLL_ANIMATION_DURATION);
    }
  };

  const handleRestart = () => {
    setWinner(null);
    setMessages([]);
    ws.current.send('REINICIAR_JOGO');
  };

  if (!player) {
    return <Login onLogin={handleLogin} />;
  }

  return (
    <div className="App">
      <WinnerPopup winner={winner} onRestart={handleRestart} />
      <h1>Corrida de Peões</h1>
      <div className="game-area">
        <div className="info-container">
          <GameInfo 
            messages={messages} 
            isMyTurn={isMyTurn} 
            players={gameState.jogadores}
            onRoll={handleRollDice}
            diceValue={diceValue}
            isRolling={isRolling}
          />
        </div>
        <div className="board-container">
          <Board gameState={gameState} prevGameState={prevGameState} />
        </div>
      </div>
    </div>
  );
}

export default App;
