import React, { useEffect, useRef, useState } from 'react';
import './Board.css';
import PlayerToken from './PlayerToken';

const BOARD_WIDTH = 900;
const BOARD_HEIGHT = 700;

const generateSerpentinePath = (numCells, numRows) => {
  const pathParts = [];
  const horizontalMargin = 60;
  const verticalMargin = 60;
  const rowHeight = (BOARD_HEIGHT - 2 * verticalMargin) / (numRows - 1);
  const startX = horizontalMargin;
  const endX = BOARD_WIDTH - horizontalMargin;

  pathParts.push(`M ${startX},${verticalMargin + (numRows - 1) * rowHeight}`);

  for (let i = 0; i < numRows; i++) {
    const y = verticalMargin + (numRows - 1 - i) * rowHeight;

    if (i % 2 === 0) {
      pathParts.push(`L ${endX},${y}`);
      if (i < numRows - 1) {
        pathParts.push(`C ${endX + 40},${y} ${endX + 40},${y - rowHeight} ${endX},${y - rowHeight}`);
      }
    } else {
      pathParts.push(`L ${startX},${y}`);
      if (i < numRows - 1) {
        pathParts.push(`C ${startX - 40},${y} ${startX - 40},${y - rowHeight} ${startX},${y - rowHeight}`);
      }
    }
  }
  return pathParts.join(' ');
};

const specialSpaces = {
  5: { text: 'Avance 5', type: 'up' },
  12: { text: 'Avance 3', type: 'up' },
  19: { text: 'Volte 5', type: 'down' },
  26: { text: 'Avance 6', type: 'up' },
  33: { text: 'Volte 3', type: 'down' },
};

const BoardCell = ({ position, number }) => {
  const isSpecial = specialSpaces[number];
  const cellClass = `board-cell-svg ${isSpecial ? 'special-' + isSpecial.type : ''}`;

  return (
    <g transform={`translate(${position.x}, ${position.y})`}>
      <circle r="22" className={cellClass}></circle>
      <text y="5" textAnchor="middle" className="cell-number-svg">{number}</text>
      {isSpecial && (
        <text y="45" textAnchor="middle" className="cell-special-text">{isSpecial.text}</text>
      )}
    </g>
  );
};

function Board({ gameState, prevGameState, numCells }) {
  const numRows = 5; // For 35 cells, 5 rows
  const pathRef = useRef(null);
  const [cellPositions, setCellPositions] = useState([]);

  useEffect(() => {
    if (pathRef.current) {
      const pathLength = pathRef.current.getTotalLength();
      const positions = [];
      for (let i = 0; i < numCells; i++) {
        const distance = (pathLength / (numCells - 1)) * i;
        const point = pathRef.current.getPointAtLength(distance);
        positions.push(point);
      }
      setCellPositions(positions);
    }
  }, [numCells]);

  const mapPositionToCoords = (position) => {
    if (position === 0) return { x: 20, y: BOARD_HEIGHT - 20 };
    if (position > numCells) position = numCells;
    if (cellPositions.length === 0) return { x: 0, y: 0 };
    return cellPositions[position - 1];
  };

  return (
    <svg width={BOARD_WIDTH} height={BOARD_HEIGHT} className="board-svg">
      <path ref={pathRef} d={generateSerpentinePath(numCells, numRows)} className="svg-path" fill="none" />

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
