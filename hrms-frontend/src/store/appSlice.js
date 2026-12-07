import { createSlice } from '@reduxjs/toolkit';

const appSlice = createSlice({
  name: 'app',
  initialState: {
    role: 'HR',
    toasts: [],
  },
  reducers: {
    setRole: (state, action) => {
      state.role = action.payload;
    },
    addToast: (state, action) => {
      state.toasts.push(action.payload);
    },
    dismissToast: (state, action) => {
      state.toasts = state.toasts.filter((t) => t.id !== action.payload);
    },
  },
});

export const { setRole, addToast, dismissToast } = appSlice.actions;

export const showToast = (message, type = 'info') => (dispatch) => {
  const id = `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`;
  dispatch(addToast({ id, message, type }));
  setTimeout(() => {
    dispatch(dismissToast(id));
  }, 4500);
};

export function extractApiError(err) {
  if (!err) return 'Request failed';
  const data = err.data;
  if (data && typeof data === 'object') {
    if (data.validationErrors) {
      const details = Object.entries(data.validationErrors)
        .map(([field, msg]) => `${field}: ${msg}`)
        .join('; ');
      return `${data.message || 'Validation failed'} — ${details}`;
    }
    if (data.message) return data.message;
  }
  if (typeof data === 'string' && data.trim()) return data;
  return err.error || err.message || `Request failed (${err.status || 'unknown'})`;
}

export default appSlice.reducer;
