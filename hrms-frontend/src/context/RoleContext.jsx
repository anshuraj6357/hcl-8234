import { createContext, useContext, useState } from 'react';

const RoleContext = createContext({
  role: 'HR',
  setRole: () => {},
  toasts: [],
  notify: () => {},
  dismissToast: () => {},
});

export function AppProvider({ children }) {
  const [role, setRole] = useState('HR');
  const [toasts, setToasts] = useState([]);

  const dismissToast = (id) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  };

  const notify = (message, type = 'info') => {
    const id = `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`;
    setToasts((prev) => [...prev, { id, message, type }]);
    setTimeout(() => {
      dismissToast(id);
    }, 4500);
  };

  return (
    <RoleContext.Provider value={{ role, setRole, toasts, notify, dismissToast }}>
      {children}
    </RoleContext.Provider>
  );
}

export function useApp() {
  return useContext(RoleContext);
}
