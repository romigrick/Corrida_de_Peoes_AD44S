import React from 'react';
import './GameInfo.css';

function GameInfo({ messages, isMyTurn, players }) {
  return (
    <div className="game-info">
      <div className="players-list">
        <h3>Jogadores</h3>
        <ul>
          {players && players.map(p => (
            <li key={p.nome} className="player-item">
              <span className="player-color-indicator" style={{ backgroundColor: p.cor.toLowerCase() }}></span>
              <span className="player-name">{p.nome}</span>
              <span className="player-position">Casa: {p.posicao}</span>
            </li>
          ))}
        </ul>
      </div>
      <div className="messages-log">
        <h3>Log do Jogo</h3>
        <div className="messages-container">
          {messages && messages.map((msg, index) => (
            <p key={index}>{msg}</p>
          ))}
        </div>
      </div>
    </div>
  );
}

export default GameInfo;