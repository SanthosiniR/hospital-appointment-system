import { createContext, useContext, useState } from "react";
import { api } from "./api.js";

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  // user = { token, userId, name, role }, kept in localStorage so refresh keeps you logged in
  const [user, setUser] = useState(() => {
    const saved = localStorage.getItem("hospital_user");
    return saved ? JSON.parse(saved) : null;
  });

  function login(data) {
    localStorage.setItem("hospital_user", JSON.stringify(data));
    setUser(data);
  }

  function logout() {
    localStorage.removeItem("hospital_user");
    setUser(null);
  }

  // Calls the backend with the saved token. If the token expired, log out.
  async function request(path, options = {}) {
    try {
      return await api(path, { ...options, token: user ? user.token : null });
    } catch (e) {
      if (e.status === 401) {
        logout();
      }
      throw e;
    }
  }

  return (
    <AuthContext.Provider value={{ user, login, logout, request }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
