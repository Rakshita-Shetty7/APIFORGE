import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { useSelector } from 'react-redux';
import { Layout } from './components/Layout';
import { LoginPage } from './pages/LoginPage';
import { OverviewPage } from './pages/OverviewPage';
import { ProjectsPage } from './pages/ProjectsPage';
import { EnvironmentsPage } from './pages/EnvironmentsPage';
import { ApiKeysPage } from './pages/ApiKeysPage';
import { PlaygroundPage } from './pages/PlaygroundPage';
import { AnalyticsPage } from './pages/AnalyticsPage';
import { RequestLogsPage } from './pages/RequestLogsPage';
import { TeamPage } from './pages/TeamPage';
import { AuditLogsPage } from './pages/AuditLogsPage';
import { SettingsPage } from './pages/SettingsPage';

function ProtectedRoute({ children }) {
  const { token } = useSelector((s) => s.auth);
  return token ? children : <Navigate to="/login" replace />;
}

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route
          path="/"
          element={
            <ProtectedRoute>
              <Layout />
            </ProtectedRoute>
          }
        >
          <Route index element={<OverviewPage />} />
          <Route path="projects" element={<ProjectsPage />} />
          <Route path="environments" element={<EnvironmentsPage />} />
          <Route path="keys" element={<ApiKeysPage />} />
          <Route path="playground" element={<PlaygroundPage />} />
          <Route path="analytics" element={<AnalyticsPage />} />
          <Route path="logs" element={<RequestLogsPage />} />
          <Route path="team" element={<TeamPage />} />
          <Route path="audit" element={<AuditLogsPage />} />
          <Route path="settings" element={<SettingsPage />} />
        </Route>
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  );
}
