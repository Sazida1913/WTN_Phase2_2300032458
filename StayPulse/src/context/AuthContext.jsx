import { useCallback, useEffect, useMemo, useState } from "react";
import api, {
  AUTH_EXPIRED_EVENT,
  clearStoredToken,
  getStoredToken,
  setStoredToken
} from "../services/api";
import { AuthContext } from "./useAuth";

function isTokenExpiredClientSide(token) {
  try {
    const parts = token.split(".");
    if (parts.length !== 3) return true;
    const base64 = parts[1].replace(/-/g, "+").replace(/_/g, "/");
    const padded = base64.padEnd(
      base64.length + ((4 - (base64.length % 4)) % 4),
      "="
    );
    const payload = JSON.parse(atob(padded));
    if (!payload.exp) return true;
    return Date.now() >= payload.exp * 1000;
  } catch {
    return true;
  }
}

function readInitialAuthState() {
  const stored = getStoredToken();
  if (!stored) {
    return { token: null, needsVerify: false, message: "" };
  }
  if (isTokenExpiredClientSide(stored)) {
    clearStoredToken();
    return {
      token: null,
      needsVerify: false,
      message: "Your session has expired. Please log in again."
    };
  }
  return { token: stored, needsVerify: true, message: "" };
}

export function AuthProvider({ children }) {
  const [initial] = useState(readInitialAuthState);
  const [user, setUser] = useState(null);
  const [token, setToken] = useState(initial.token);
  const [loading, setLoading] = useState(initial.needsVerify);
  const [sessionMessage, setSessionMessage] = useState(initial.message);

  const clearAuth = useCallback((message = "") => {
    clearStoredToken();
    setToken(null);
    setUser(null);
    setSessionMessage(message);
  }, []);

  const refreshProfile = useCallback(async () => {
    const currentToken = getStoredToken();
    if (!currentToken || isTokenExpiredClientSide(currentToken)) {
      clearAuth(
        currentToken
          ? "Your session has expired. Please log in again."
          : ""
      );
      setLoading(false);
      return null;
    }

    try {
      const response = await api.get("/api/users/me");
      setUser(response.data);
      setToken(currentToken);
      setSessionMessage("");
      return response.data;
    } catch (error) {
      if (error.response?.status === 401) {
        const message =
          error.response?.data?.message ||
          "Your session has expired. Please log in again.";
        clearAuth(message);
      }
      return null;
    } finally {
      setLoading(false);
    }
  }, [clearAuth]);

  useEffect(() => {
    if (!initial.needsVerify) {
      return undefined;
    }

    let active = true;

    api
      .get("/api/users/me")
      .then((response) => {
        if (!active) return;
        setUser(response.data);
        setSessionMessage("");
      })
      .catch((error) => {
        if (!active) return;
        if (error.response?.status === 401) {
          const message =
            error.response?.data?.message ||
            "Your session has expired. Please log in again.";
          clearStoredToken();
          setToken(null);
          setUser(null);
          setSessionMessage(message);
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });

    return () => {
      active = false;
    };
  }, [initial.needsVerify]);

  useEffect(() => {
    const handleAuthExpired = (event) => {
      const message =
        event.detail?.message ||
        "Your session has expired. Please log in again.";
      clearAuth(message);
    };

    window.addEventListener(AUTH_EXPIRED_EVENT, handleAuthExpired);
    return () => {
      window.removeEventListener(AUTH_EXPIRED_EVENT, handleAuthExpired);
    };
  }, [clearAuth]);

  const login = useCallback(async (email, password) => {
    const response = await api.post("/api/auth/login", {
      email: email.trim(),
      password
    });

    const { token: accessToken, user: profile } = response.data;
    setStoredToken(accessToken);
    setToken(accessToken);
    setUser(profile);
    setSessionMessage("");
    return profile;
  }, []);

  const logout = useCallback(() => {
    clearAuth("");
  }, [clearAuth]);

  const clearSessionMessage = useCallback(() => {
    setSessionMessage("");
  }, []);

  const value = useMemo(
    () => ({
      user,
      token,
      loading,
      isAuthenticated: Boolean(token && user),
      sessionMessage,
      login,
      logout,
      refreshProfile,
      clearSessionMessage
    }),
    [
      user,
      token,
      loading,
      sessionMessage,
      login,
      logout,
      refreshProfile,
      clearSessionMessage
    ]
  );

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  );
}
