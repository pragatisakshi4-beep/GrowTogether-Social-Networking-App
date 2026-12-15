import { useEffect, useState } from 'react';
import { Lock, Save, Sparkles } from 'lucide-react';
import { aiApi, authApi, extractErrorMessage, userApi } from '../api/client';
import { StatusAlert } from '../components/StatusAlert';
import { useAuth } from '../context/AuthContext';

export function SettingsPage() {
  const { refreshUser } = useAuth();
  const [profileForm, setProfileForm] = useState({
    fullName: '',
    headline: '',
    location: '',
    website: '',
  });
  const [pwForm, setPwForm] = useState({ currentPassword: '', newPassword: '' });
  const [aiStatus, setAiStatus] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => {
    userApi.getMe().then((p) => {
      setProfileForm({
        fullName: p.fullName || '',
        headline: p.headline || '',
        location: p.location || '',
        website: p.website || '',
      });
    }).catch(() => {});
    aiApi.status().then(setAiStatus).catch(() => {});
  }, []);

  const handleSaveAccount = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await userApi.updateMe(profileForm);
      await refreshUser();
      setSuccess('Account details updated.');
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleChangePassword = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      const res = await authApi.changePassword(pwForm);
      setPwForm({ currentPassword: '', newPassword: '' });
      setSuccess(res.message);
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  return (
    <div className="max-w-3xl space-y-6">
      <div>
        <h1 className="text-2xl font-extrabold text-slate-900">Settings</h1>
        <p className="text-sm text-slate-500">Manage your account preferences, security, and Grow AI configuration.</p>
      </div>

      <StatusAlert type="error" message={error} onClose={() => setError('')} />
      <StatusAlert type="success" message={success} onClose={() => setSuccess('')} />

      <form onSubmit={handleSaveAccount} className="card-surface p-6 space-y-4">
        <h2 className="text-lg font-bold text-slate-900">Account Profile</h2>
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Full Name</label>
            <input
              required
              value={profileForm.fullName}
              onChange={(e) => setProfileForm({ ...profileForm, fullName: e.target.value })}
              className="input-field"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Headline</label>
            <input
              value={profileForm.headline}
              onChange={(e) => setProfileForm({ ...profileForm, headline: e.target.value })}
              className="input-field"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Location</label>
            <input
              value={profileForm.location}
              onChange={(e) => setProfileForm({ ...profileForm, location: e.target.value })}
              className="input-field"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Website</label>
            <input
              value={profileForm.website}
              onChange={(e) => setProfileForm({ ...profileForm, website: e.target.value })}
              className="input-field"
            />
          </div>
        </div>
        <button type="submit" className="btn-primary">
          <Save className="h-4 w-4" /> Save Account Settings
        </button>
      </form>

      <form onSubmit={handleChangePassword} className="card-surface p-6 space-y-4">
        <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
          <Lock className="h-4 w-4 text-emerald-600" /> Change Password
        </h2>
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Current Password</label>
            <input
              type="password"
              required
              value={pwForm.currentPassword}
              onChange={(e) => setPwForm({ ...pwForm, currentPassword: e.target.value })}
              className="input-field"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">New Password</label>
            <input
              type="password"
              required
              minLength={6}
              value={pwForm.newPassword}
              onChange={(e) => setPwForm({ ...pwForm, newPassword: e.target.value })}
              className="input-field"
            />
          </div>
        </div>
        <button type="submit" className="btn-secondary">
          Update Password
        </button>
      </form>

      {aiStatus && (
        <div className="card-surface p-6 space-y-2">
          <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
            <Sparkles className="h-4 w-4 text-emerald-600" /> Grow AI Integration Status
          </h2>
          <p className="text-sm text-slate-700">
            Active Mode: <span className="font-bold">{aiStatus.activeMode}</span> (Provider: {aiStatus.provider})
          </p>
          <p className="text-xs text-slate-500">{aiStatus.notice}</p>
        </div>
      )}
    </div>
  );
}
