import { createSlice } from '@reduxjs/toolkit';

const savedTheme = localStorage.getItem('apiforge_theme') || 'dark';
if (savedTheme === 'dark') {
  document.documentElement.classList.add('dark');
} else {
  document.documentElement.classList.remove('dark');
}

const uiSlice = createSlice({
  name: 'ui',
  initialState: {
    theme: savedTheme,
    selectedProjectId: null,
    selectedEnvironment: 'DEVELOPMENT',
    toasts: [],
  },
  reducers: {
    toggleTheme(state) {
      state.theme = state.theme === 'dark' ? 'light' : 'dark';
      localStorage.setItem('apiforge_theme', state.theme);
      if (state.theme === 'dark') {
        document.documentElement.classList.add('dark');
      } else {
        document.documentElement.classList.remove('dark');
      }
    },
    setSelectedProjectId(state, action) {
      state.selectedProjectId = action.payload;
    },
    setSelectedEnvironment(state, action) {
      state.selectedEnvironment = action.payload;
    },
    addToast(state, action) {
      state.toasts.push({
        id: Date.now() + Math.random(),
        type: action.payload.type || 'info',
        message: action.payload.message,
      });
    },
    removeToast(state, action) {
      state.toasts = state.toasts.filter((t) => t.id !== action.payload);
    },
    resetUiState(state) {
      state.selectedProjectId = null;
      state.selectedEnvironment = 'DEVELOPMENT';
      state.toasts = [];
    },
  },
});

export const {
  toggleTheme,
  setSelectedProjectId,
  setSelectedEnvironment,
  addToast,
  removeToast,
  resetUiState,
} = uiSlice.actions;
export default uiSlice.reducer;
