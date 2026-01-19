import React, { useState, useEffect, useCallback, useRef } from 'react';
import './App.css';
import Board from './components/Board';
import GameInfo from './components/GameInfo';
import WinnerPopup from './components/WinnerPopup';

const WEBSOCKET_URL = 'ws://localhost:8080';

function App() {
  const [gameState, setGameState] = useState({ jogadores: [], status: 'AGUARDANDO' });
  const [boardSize, setBoardSize] = useState(0);
  const [messages, setMessages] = useState([]);
  const [winner, setWinner] = useState(null);
  const [player, setPlayer] = useState({ nome: 'Viewer' });
  const [isMyTurn, setIsMyTurn] = useState(false);
  const ws = useRef(null);

  const processMessage = useCallback(rawMessage => {
    const [command, ...args] = rawMessage.split(';');
    const payload = args.join(';');

    switch (command) {
      case 'TABULEIRO':
        setBoardSize(parseInt(payload, 10));
        setMessages(prev => [`Tabuleiro configurado com ${payload} casas.`, ...prev]);
        break;
      case 'CONFIGURACAO_JOGO':
        setBoardSize(parseInt(payload, 10));
        setMessages(prev => [`Tabuleiro configurado com ${payload} casas.`, ...prev]);
        break;
      case 'BEM_VINDO':
        setPlayer(prev => ({
          ...prev,
          id: payload.split(';')[0],
          cor: payload.split(';')[1]
        }));
        break;
      case 'ATUALIZACAO_JOGO':
        if (payload === '') {
          setGameState({ jogadores: [], status: 'AGUARDANDO' });
          break;
        }
        const playersData = payload.split(';').map(p => {
          const [nome, cor, posicao] = p.split(':');
          if (nome && cor && posicao !== undefined) {
            return { nome, cor, posicao: parseInt(posicao, 10) };
          }
          return null;
        });
        setGameState(prev => ({ ...prev, jogadores: playersData }));
        break;
      case 'INFO':
        setMessages(prev => [payload, ...prev]);
        break;
      case 'JOGO_INICIOU':
        setMessages(prev => ["O JOGO COMEÇOU!", ...prev]);
        break;
      case 'SUA_VEZ':
        setIsMyTurn(true);
        setMessages(prev => [">>> É a sua vez!", ...prev]);
        break;
      case 'FIM_DE_JOGO':
        setWinner(payload);
        setIsMyTurn(false);
        break;
      default:
        break;
    }
  }, []);

  const connect = useCallback(() => {
    if (ws.current) {
      ws.current.close();
    }
    ws.current = new WebSocket(WEBSOCKET_URL);

    ws.current.onopen = () => {
      setMessages(prev => ['Conectado ao servidor.', ...prev]);
      ws.current.send(`REGISTRAR:Viewer`);
    };

    ws.current.onmessage = event => processMessage(event.data);

    ws.current.onclose = () => {
      setMessages(prev => ['Desconectado do servidor.', ...prev]);
    };
  }, [processMessage]);

  useEffect(() => {
    connect();
  }, [connect]);

  return (
    <div className="App">
      <h1>Corrida de Peões</h1>
      <div className="game-area">
        <div className="info-container">
          <GameInfo
            messages={messages}
            isMyTurn={isMyTurn}
            players={gameState.jogadores}
          />
        </div>
        <div className="board-container">
          {boardSize > 0 ? (
            <Board
              gameState={gameState}
              numCells={boardSize}
            />
          ) : (
            <h2>Aguardando configuração do servidor...</h2>
          )}
        </div>
      </div>
      <WinnerPopup winner={winner} onRestart={() => window.location.reload()} />
    </div>

  );
}

export default App;
