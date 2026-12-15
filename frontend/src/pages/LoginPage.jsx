import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Sprout, LogIn, KeyRound } from 'lucide-react';
import { authApi, extractErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { StatusAlert } from '../components/StatusAlert';

export function LoginPage() {
  const { loginSuccess } = useAuth();
  const navigate = useNavigate();

  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [mode, setMode] = useState('login'); // 'login' | 'forgot' | 'reset'
  const [resetEmail, setResetEmail] = useState('');
  const [resetToken, setResetToken] = useState('');
  const [newPassword, setNewPassword] = useState('');

  const handleLogin = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    setLoading(true);
    try {
      const data = await authApi.login({ identifier, password });
      loginSuccess(data);
      navigate(data.user?.role === 'ADMIN' ? '/admin' : '/feed');
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  const handleForgot = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await authApi.forgotPassword({ email: resetEmail });
      setResetToken(res.resetToken || '');
      setSuccess(`${res.message} Token: ${res.resetToken}`);
      setMode('reset');
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  const handleReset = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await authApi.resetPassword({ token: resetToken, newPassword });
      setSuccess(res.message);
      setMode('login');
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  const fillDemo = (id, pass) => {
    setMode('login');
    setIdentifier(id);
    setPassword(pass);
    setError('');
  };

  return (
    <div className="min-h-screen bg-slate-50 flex items-center justify-center px-4 py-12">
      <div className="w-full max-w-md card-surface p-8 space-y-6">
        <div className="text-center space-y-2">
          <Link to="/" className="inline-flex items-center gap-2 text-emerald-700 font-extrabold text-xl">
            <Sprout className="h-6 w-6" /> GrowTogether
          </Link>
          <h1 className="text-2xl font-extrabold text-slate-900">
            {mode === 'login' ? 'Welcome back' : mode === 'forgot' ? 'Forgot password' : 'Set new password'}
          </h1>
          <p className="text-sm text-slate-500">
            {mode === 'login'
              ? 'Log in to check your feed, goals, and messages.'
              : 'Recover access to your GrowTogether account.'}
          </p>
        </div>

        <StatusAlert type="error" message={error} onClose={() => setError('')} />
        <StatusAlert type="success" message={success} onClose={() => setSuccess('')} />

        {mode === 'login' && (
          <>
            <form onSubmit={handleLogin} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold text-slate-700 mb-1">Email or Username</label>
                <input
                  type="text"
                  required
                  value={identifier}
                  onChange={(e) => setIdentifier(e.target.value)}
                  placeholder="priya@growtogether.app or priya_dev"
                  className="input-field"
                />
              </div>
              <div>
                <div className="flex items-center justify-between mb-1">
                  <label className="text-xs font-semibold text-slate-700">Password</label>
                  <button
                    type="button"
                    onClick={() => setMode('forgot')}
                    className="text-xs font-semibold text-emerald-700 hover:underline"
                  >
                    Forgot password?
                  </button>
                </div>
                <input
                  type="password"
                  required
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Enter your password"
                  className="input-field"
                />
              </div>
              <button type="submit" disabled={loading} className="btn-primary w-full">
                <LogIn className="h-4 w-4" />
                {loading ? 'Signing in...' : 'Log In'}
              </button>
            </form>

            {/* Quick demo buttons */}
            <div className="rounded-xl bg-slate-50 p-3.5 border border-slate-200 space-y-2">
              <p className="text-xs font-bold text-slate-700">Demo Accounts (Seeded Sample Data):</p>
              <div className="grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={() => fillDemo('priya@growtogether.app', 'User@123')}
                  className="btn-secondary py-1.5 text-xs"
                >
                  User (Priya)
                </button>
                <button
                  type="button"
                  onClick={() => fillDemo('admin@growtogether.app', 'Admin@123')}
                  className="btn-secondary py-1.5 text-xs"
                >
                  Admin (Aarav)
                </button>
              </div>
            </div>
          </>
        )}

        {mode === 'forgot' && (
          <form onSubmit={handleForgot} className="space-y-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Account Email</label>
              <input
                type="email"
                required
                value={resetEmail}
                onChange={(e) => setResetEmail(e.target.value)}
                placeholder="you@example.com"
                className="input-field"
              />
            </div>
            <button type="submit" disabled={loading} className="btn-primary w-full">
              <KeyRound className="h-4 w-4" />
              {loading ? 'Generating token...' : 'Generate Reset Token'}
            </button>
            <button type="button" onClick={() => setMode('login')} className="btn-secondary w-full">
              Back to Log In
            </button>
          </form>
        )}

        {mode === 'reset' && (
          <form onSubmit={handleReset} className="space-y-4">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Reset Token</label>
              <input
                type="text"
                required
                value={resetToken}
                onChange={(e) => setResetToken(e.target.value)}
                className="input-field"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">New Password</label>
              <input
                type="password"
                required
                minLength={6}
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                placeholder="Minimum 6 characters"
                className="input-field"
              />
            </div>
            <button type="submit" disabled={loading} className="btn-primary w-full">
              {loading ? 'Resetting...' : 'Reset Password'}
            </button>
            <button type="button" onClick={() => setMode('login')} className="btn-secondary w-full">
              Back to Log In
            </button>
          </form>
        )}

        <p className="text-center text-sm text-slate-600">
          New to GrowTogether?{' '}
          <Link to="/register" className="font-semibold text-emerald-700 hover:underline">
            Create an account
          </Link>
        </p>
      </div>
    </div>
  );
}
