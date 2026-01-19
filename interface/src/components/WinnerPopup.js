import React from 'react';
import './WinnerPopup.css';

function WinnerPopup({ winner, onRestart }) {
  if (!winner) {
    return null;
  }

  return (
    <div className="popup-overlay">
      <div className="popup-content">
        <div className="trophy-icon">🏆</div>
        <h2>Vitória!</h2>
        <p>O jogador <strong>{winner}</strong> venceu a corrida!</p>
        <button onClick={onRestart} className="restart-button">
          Jogar Novamente
        </button>
      </div>
    </div>
  );
}

export default WinnerPopup;
