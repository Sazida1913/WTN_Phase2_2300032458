import axios from "axios";

const AUTH_API_URL =
  import.meta.env.VITE_API_URL || "http://localhost:8081";
const HOTEL_API_URL =
  import.meta.env.VITE_HOTEL_API_URL || "http://localhost:8082";
const ROOM_API_URL =
  import.meta.env.VITE_ROOM_API_URL || "http://localhost:8083";
const BOOKING_API_URL =
  import.meta.env.VITE_BOOKING_API_URL || "http://localhost:8084";

const TOKEN_STORAGE_KEY = "token";

export const AUTH_EXPIRED_EVENT = "staypulse:auth-expired";

export function getStoredToken() {
  return sessionStorage.getItem(TOKEN_STORAGE_KEY);
}

export function setStoredToken(token) {
  if (token) {
    sessionStorage.setItem(TOKEN_STORAGE_KEY, token);
  } else {
    sessionStorage.removeItem(TOKEN_STORAGE_KEY);
  }
}

export function clearStoredToken() {
  sessionStorage.removeItem(TOKEN_STORAGE_KEY);
}

function attachInterceptors(instance) {
  instance.interceptors.request.use(
    (config) => {
      const token = getStoredToken();
      if (token) {
        config.headers.Authorization = `Bearer ${token}`;
      }
      return config;
    },
    (error) => Promise.reject(error)
  );

  instance.interceptors.response.use(
    (response) => response,
    (error) => {
      const status = error.response?.status;
      const url = error.config?.url || "";
      const isAuthEndpoint =
        url.includes("/api/auth/login") ||
        url.includes("/api/auth/register");

      if (status === 401 && !isAuthEndpoint) {
        const hadToken = Boolean(getStoredToken());
        clearStoredToken();

        if (hadToken) {
          const message =
            error.response?.data?.message ||
            "Your session has expired. Please log in again.";
          window.dispatchEvent(
            new CustomEvent(AUTH_EXPIRED_EVENT, {
              detail: { message }
            })
          );
        }
      }

      return Promise.reject(error);
    }
  );

  return instance;
}

function createApiClient(baseURL) {
  return attachInterceptors(
    axios.create({
      baseURL,
      headers: {
        "Content-Type": "application/json",
        Accept: "application/json"
      }
    })
  );
}

export const authApi = createApiClient(AUTH_API_URL);
export const hotelApi = createApiClient(HOTEL_API_URL);
export const roomApi = createApiClient(ROOM_API_URL);
export const bookingApi = createApiClient(BOOKING_API_URL);

export default authApi;
