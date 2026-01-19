import React, { useState, useEffect } from 'react';
import './Dice.css';

function Dice({ onRoll, disabled, value, isRolling }) {
  const [displayValue, setDisplayValue] = useState(value);

  useEffect(() => {
    let rollInterval;
    if (isRolling) {
      // Inicia o intervalo para randomizar os números
      rollInterval = setInterval(() => {
        const randomValue = Math.floor(Math.random() * 6) + 1;
        setDisplayValue(randomValue);
      }, 80); // Muda o número a cada 80ms
    }

    // Limpa o intervalo quando a animação para
    return () => {
      clearInterval(rollInterval);
    };
  }, [isRolling]);

  // Quando não está rolando, garante que o valor final seja exibido
  useEffect(() => {
    if (!isRolling) {
      setDisplayValue(value);
    }
  }, [value, isRolling]);

  return (
    <button 
      onClick={onRoll} 
      disabled={disabled || isRolling} 
      className={`dice-button ${isRolling ? 'rolling' : ''}`}
    >
      <span className="dice-value">{displayValue}</span>
    </button>
  );
}

export default Dice;