import React from 'react';
import ReactDOM from 'react-dom/client';
import Checkout from './Checkout';
import Success from './Success';
import './styles.css';

function App() {
  if (
    window.location.pathname ===
    '/success'
  ) {
    return <Success />;
  }

  return <Checkout />;
}

ReactDOM.createRoot(
  document.getElementById('root')!,
).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>,
);