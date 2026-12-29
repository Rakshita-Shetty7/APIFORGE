import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '';

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use((config) => {
  const token = sessionStorage.getItem('apiforge_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      sessionStorage.removeItem('apiforge_token');
      sessionStorage.removeItem('apiforge_user');
    }
    return Promise.reject(error);
  }
);

// Separate client for Playground gateway calls (no JWT, uses ephemeral X-API-Key)
export const gatewayClient = axios.create({
  baseURL: API_BASE_URL,
});
