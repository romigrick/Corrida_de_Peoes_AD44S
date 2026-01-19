import React, { useState } from 'react';
import './Login.css';

function Login({ onLogin }) {
  const [name, setName] = useState('');

  const handleSubmit = (e) => {
    e.preventDefault();
    if (name.trim()) {
      onLogin(name.trim());
    }
  };

  return (
    <div className="login-container">
      <form onSubmit={handleSubmit} className="login-form">
        <h2>Bem-vindo à Corrida de Peões!</h2>
        <p>Digite seu nome para começar</p>
        <input
          type="text"
          value={name}
          onChange={(e) => setName(e.target.value)}
          placeholder="Seu nome"
          className="login-input"
          autoFocus
        />
        <button type="submit" className="login-button">Entrar no Jogo</button>
      </form>
    </div>
  );
}

export default Login;
