import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ProtectedRoute } from './components/ProtectedRoute';
import { AppLayout } from './components/AppLayout';
import { LandingPage } from './pages/LandingPage';
import { RegisterPage } from './pages/RegisterPage';
import { LoginPage } from './pages/LoginPage';
import { HomeFeedPage } from './pages/HomeFeedPage';
import { ProfilePage } from './pages/ProfilePage';
import { ExplorePage } from './pages/ExplorePage';
import { GoalsDashboardPage } from './pages/GoalsDashboardPage';
import { AiAssistantPage } from './pages/AiAssistantPage';
import { MessagesPage } from './pages/MessagesPage';
import { NotificationsPage } from './pages/NotificationsPage';
import { SettingsPage } from './pages/SettingsPage';
import { AdminDashboardPage } from './pages/AdminDashboardPage';

function WithLayout({ children, requireAdmin = false }) {
  return (
    <ProtectedRoute requireAdmin={requireAdmin}>
      <AppLayout>{children}</AppLayout>
    </ProtectedRoute>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<LandingPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/login" element={<LoginPage />} />

          <Route path="/feed" element={<WithLayout><HomeFeedPage /></WithLayout>} />
          <Route path="/profile" element={<WithLayout><ProfilePage /></WithLayout>} />
          <Route path="/profile/:username" element={<WithLayout><ProfilePage /></WithLayout>} />
          <Route path="/explore" element={<WithLayout><ExplorePage /></WithLayout>} />
          <Route path="/goals" element={<WithLayout><GoalsDashboardPage /></WithLayout>} />
          <Route path="/ai-assistant" element={<WithLayout><AiAssistantPage /></WithLayout>} />
          <Route path="/messages" element={<WithLayout><MessagesPage /></WithLayout>} />
          <Route path="/notifications" element={<WithLayout><NotificationsPage /></WithLayout>} />
          <Route path="/settings" element={<WithLayout><SettingsPage /></WithLayout>} />
          <Route path="/admin" element={<WithLayout requireAdmin><AdminDashboardPage /></WithLayout>} />

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
