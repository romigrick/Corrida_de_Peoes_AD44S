import React, { useEffect, useRef, useState } from 'react';
import './Board.css';
import PlayerToken from './PlayerToken';

const BOARD_WIDTH = 900;
const BOARD_HEIGHT = 700;
const NUM_CELLS = 63;
const NUM_ROWS = 7;

const generateSerpentinePath = () => {
  const pathParts = [];
  const horizontalMargin = 60;
  const verticalMargin = 60;
  const rowHeight = (BOARD_HEIGHT - 2 * verticalMargin) / (NUM_ROWS - 1);
  const startX = horizontalMargin;
  const endX = BOARD_WIDTH - horizontalMargin;

  pathParts.push(`M ${startX},${verticalMargin + (NUM_ROWS - 1) * rowHeight}`);

  for (let i = 0; i < NUM_ROWS; i++) {
    const y = verticalMargin + (NUM_ROWS - 1 - i) * rowHeight;
    
    if (i % 2 === 0) {
      pathParts.push(`L ${endX},${y}`);
      if (i < NUM_ROWS - 1) {
        pathParts.push(`C ${endX + 40},${y} ${endX + 40},${y - rowHeight} ${endX},${y - rowHeight}`);
      }
    } else {
      pathParts.push(`L ${startX},${y}`);
      if (i < NUM_ROWS - 1) {
        pathParts.push(`C ${startX - 40},${y} ${startX - 40},${y - rowHeight} ${startX},${y - rowHeight}`);
      }
    }
  }
  return pathParts.join(' ');
};

const SVG_PATH = generateSerpentinePath();

const specialSpaces = {
  5: { text: 'Avance 5', type: 'up' },
  12: { text: 'Avance 8', type: 'up' },
  19: { text: 'Volte 10', type: 'down' },
  // ... (restante das casas)
};

const BoardCell = ({ position, number }) => {
  const isSpecial = specialSpaces[number];
  const cellClass = `board-cell-svg ${isSpecial ? 'special-' + isSpecial.type : ''}`;

  return (
    <g transform={`translate(${position.x}, ${position.y})`}>
      <circle r="22" className={cellClass}></circle>
      <text y="5" textAnchor="middle" className="cell-number-svg">{number}</text>
    </g>
  );
};

function Board({ gameState, prevGameState }) {
  const pathRef = useRef(null);
  const [cellPositions, setCellPositions] = useState([]);

  useEffect(() => {
    if (pathRef.current) {
      const pathLength = pathRef.current.getTotalLength();
      const positions = [];
      for (let i = 0; i < NUM_CELLS; i++) {
        const distance = (pathLength / (NUM_CELLS - 1)) * i;
        const point = pathRef.current.getPointAtLength(distance);
        positions.push(point);
      }
      setCellPositions(positions);
    }
  }, []);

  const mapPositionToCoords = (position) => {
    if (position === 0) return { x: 20, y: BOARD_HEIGHT - 20 };
    if (position > NUM_CELLS) position = NUM_CELLS;
    if (cellPositions.length === 0) return { x: 0, y: 0 };
    return cellPositions[position - 1];
  };

  return (
    <svg width={BOARD_WIDTH} height={BOARD_HEIGHT} className="board-svg">
      <path ref={pathRef} d={SVG_PATH} className="svg-path" fill="none" />

      {cellPositions.length > 0 && (
        <>
          {cellPositions.map((pos, i) => (
            <BoardCell key={i} position={pos} number={i + 1} />
          ))}
          
          {gameState && gameState.jogadores.map((player, index) => {
            const prevPlayer = prevGameState?.jogadores.find(p => p.nome === player.nome);
            return (
              <PlayerToken
                key={player.nome}
                player={player}
                prevPlayer={prevPlayer}
                mapPositionToCoords={mapPositionToCoords}
                offset={index * 5}
              />
            );
          })}
        </>
      )}
    </svg>
  );
}

export default Board;
