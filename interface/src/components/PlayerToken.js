import React, { useEffect, useState } from 'react';
import './PlayerToken.css';

const colorMap = {
  vermelho: '#ef4444',
  azul: '#3b82f6',
  verde: '#22c55e',
  amarelo: '#eab308',
};

const PlayerToken = ({ player, prevPlayer, mapPositionToCoords, offset = 0 }) => {
  // A posição visual real do token na tela
  const [visualPosition, setVisualPosition] = useState(mapPositionToCoords(player.posicao));

  useEffect(() => {
    const startPos = prevPlayer?.posicao ?? player.posicao;
    const endPos = player.posicao;

    // Se não houve mudança, apenas garante que a posição visual está correta
    if (startPos === endPos) {
      setVisualPosition(mapPositionToCoords(endPos));
      return;
    }

    const timeoutIds = []; // Armazena os IDs dos timeouts para poder cancelá-los
    const distance = endPos - startPos;
    const direction = distance > 0 ? 1 : -1;
    const hopDelay = 250; // ms por casa, mais lento para ver os pulos claramente

    // Loop para agendar cada "salto"
    for (let i = 1; i <= Math.abs(distance); i++) {
      const nextPos = startPos + i * direction;
      const timeoutId = setTimeout(() => {
        setVisualPosition(mapPositionToCoords(nextPos));
      }, i * hopDelay);
      timeoutIds.push(timeoutId);
    }

    // Função de limpeza do useEffect: é executada quando o efeito vai rodar novamente
    // ou quando o componente é desmontado.
    return () => {
      // Cancela todos os saltos agendados da animação anterior
      timeoutIds.forEach(clearTimeout);
    };
  }, [player.posicao, prevPlayer, mapPositionToCoords]);

  const playerColor = colorMap[player.cor.toLowerCase()] || '#6b7280';
  const gradientId = `grad-${player.cor}`;

  const style = {
    transform: `translate(${visualPosition.x}px, ${visualPosition.y}px)`,
  };

  return (
    <g className="player-token-svg" style={style}>
      <defs>
        <radialGradient id={gradientId} cx="0.3" cy="0.3" r="0.7">
          <stop offset="0%" style={{ stopColor: 'white', stopOpacity: 0.7 }} />
          <stop offset="100%" style={{ stopColor: playerColor }} />
        </radialGradient>
      </defs>
      
      <ellipse cx={offset} cy={20 + offset} rx="12" ry="4" fill="black" opacity="0.2" />
      
      <g transform={`translate(${offset}, ${offset})`}>
        <path d="M -15 15 L 15 15 L 12 0 L -12 0 Z" fill={playerColor} stroke="#000" strokeOpacity="0.2" />
        <circle cx="0" cy="-5" r="15" fill={`url(#${gradientId})`} stroke="#000" strokeOpacity="0.2" />
      </g>
    </g>
  );
};

export default PlayerToken;