import { configureStore } from '@reduxjs/toolkit';
import appReducer from './appSlice';
import { hrmsApiSlice } from './hrmsApiSlice';

export const store = configureStore({
  reducer: {
    app: appReducer,
    [hrmsApiSlice.reducerPath]: hrmsApiSlice.reducer,
  },
  middleware: (getDefaultMiddleware) =>
    getDefaultMiddleware().concat(hrmsApiSlice.middleware),
});
