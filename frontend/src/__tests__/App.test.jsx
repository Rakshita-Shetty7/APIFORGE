import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { Provider } from 'react-redux';
import { MemoryRouter } from 'react-router-dom';
import { configureStore } from '@reduxjs/toolkit';
import authReducer from '../store/authSlice';
import uiReducer from '../store/uiSlice';
import { LoginPage } from '../pages/LoginPage';
import { ProjectsPage } from '../pages/ProjectsPage';
import { ApiKeysPage } from '../pages/ApiKeysPage';
import { OverviewPage } from '../pages/OverviewPage';
import { apiClient } from '../api/client';

jest.mock('../api/client', () => ({
  apiClient: {
    get: jest.fn(),
    post: jest.fn(),
    patch: jest.fn(),
    delete: jest.fn(),
  },
  gatewayClient: {
    request: jest.fn(),
  },
}));

function renderWithStore(ui, { role = 'ADMIN' } = {}) {
  const store = configureStore({
    reducer: { auth: authReducer, ui: uiReducer },
    preloadedState: {
      auth: { token: 'jwt-test', user: { id: 1, fullName: 'Test User', email: 'test@apiforge.demo', globalRole: role }, loading: false, error: null },
      ui: { theme: 'dark', selectedProjectId: 1, selectedEnvironment: 'DEVELOPMENT', toasts: [] },
    },
  });
  return render(
    <Provider store={store}>
      <MemoryRouter>{ui}</MemoryRouter>
    </Provider>
  );
}

describe('APIForge Frontend Core Components', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  test('LoginPage validates required fields', async () => {
    renderWithStore(<LoginPage />);
    fireEvent.click(screen.getByRole('button', { name: /Sign In to Workspace/i }));
    expect(await screen.findByText(/Email is required/i)).toBeInTheDocument();
    expect(await screen.findByText(/Password is required/i)).toBeInTheDocument();
  });

  test('ProjectsPage hides New Project button for VIEWER and shows for ADMIN', async () => {
    apiClient.get.mockResolvedValue({ data: [] });
    const { unmount } = renderWithStore(<ProjectsPage />, { role: 'VIEWER' });
    await waitFor(() => expect(apiClient.get).toHaveBeenCalled());
    expect(screen.queryByRole('button', { name: /New Project/i })).not.toBeInTheDocument();
    unmount();

    renderWithStore(<ProjectsPage />, { role: 'ADMIN' });
    await waitFor(() => expect(screen.getByRole('button', { name: /New Project/i })).toBeInTheDocument());
  });

  test('ApiKeysPage renders masked key and opens creation dialog', async () => {
    apiClient.get.mockImplementation((url) => {
      if (url.includes('/keys')) {
        return Promise.resolve({
          data: [{ id: 1, name: 'Dev Key', maskedKey: 'af_dev_abc_••••••••', environmentType: 'DEVELOPMENT', scopes: ['read:products'], status: 'ACTIVE' }],
        });
      }
      return Promise.resolve({ data: [{ id: 10, name: 'Dev', environmentType: 'DEVELOPMENT' }] });
    });

    renderWithStore(<ApiKeysPage />, { role: 'ADMIN' });
    expect(await screen.findByText('af_dev_abc_••••••••')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /Generate Key/i }));
    expect(screen.getByText(/Allowed Scopes/i)).toBeInTheDocument();
  });

  test('OverviewPage renders loading skeleton and error state', async () => {
    apiClient.get.mockRejectedValue(new Error('Network down'));
    renderWithStore(<OverviewPage />);
    expect(screen.getByTestId('overview-skeleton')).toBeInTheDocument();
    expect(await screen.findByRole('alert')).toHaveTextContent(/Failed to load dashboard overview/i);
  });
});
