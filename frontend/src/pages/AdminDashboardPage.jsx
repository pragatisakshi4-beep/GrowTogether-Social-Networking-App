import { useEffect, useState } from 'react';
import { ShieldCheck, Users, FileText, Target, AlertTriangle, Check, Trash2 } from 'lucide-react';
import { adminApi, extractErrorMessage } from '../api/client';
import { StatusAlert } from '../components/StatusAlert';

export function AdminDashboardPage() {
  const [dashboard, setDashboard] = useState(null);
  const [users, setUsers] = useState([]);
  const [reports, setReports] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadAll = async () => {
    setLoading(true);
    setError('');
    try {
      const [dash, uPage, rPage] = await Promise.all([
        adminApi.dashboard(),
        adminApi.users(0, 30),
        adminApi.reports('ALL', 0, 30),
      ]);
      setDashboard(dash);
      setUsers(uPage.content || []);
      setReports(rPage.content || []);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const handleToggleUserEnabled = async (u) => {
    try {
      const updated = await adminApi.updateUser(u.id, { enabled: !u.enabled });
      setUsers((prev) => prev.map((item) => (item.id === u.id ? updated : item)));
      setSuccess(`Updated user @${u.username}.`);
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleToggleRole = async (u) => {
    try {
      const nextRole = u.role === 'ADMIN' ? 'USER' : 'ADMIN';
      const updated = await adminApi.updateUser(u.id, { role: nextRole });
      setUsers((prev) => prev.map((item) => (item.id === u.id ? updated : item)));
      setSuccess(`Changed @${u.username} role to ${nextRole}.`);
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleResolveReport = async (reportId, action) => {
    try {
      const updated = await adminApi.resolveReport(reportId, action);
      setReports((prev) => prev.map((r) => (r.id === reportId ? updated : r)));
      setSuccess(action === 'REMOVE_POST' ? 'Reported post removed.' : 'Report dismissed.');
      const dash = await adminApi.dashboard();
      setDashboard(dash);
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  if (loading) {
    return <div className="card-surface p-8 text-center text-sm text-slate-500">Loading admin dashboard...</div>;
  }

  const stats = dashboard?.stats;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-extrabold text-slate-900 flex items-center gap-2">
          <ShieldCheck className="h-6 w-6 text-emerald-600" /> Admin Dashboard
        </h1>
        <p className="text-sm text-slate-500">Monitor platform metrics, manage user accounts, and moderate reported content.</p>
      </div>

      <StatusAlert type="error" message={error} onClose={() => setError('')} />
      <StatusAlert type="success" message={success} onClose={() => setSuccess('')} />

      {stats && (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <div className="card-surface p-4 flex items-center gap-3">
            <Users className="h-8 w-8 text-emerald-600" />
            <div>
              <p className="text-xs text-slate-500">Registered Users</p>
              <p className="text-xl font-extrabold text-slate-900">{stats.totalUsers} ({stats.activeUsers} active)</p>
            </div>
          </div>
          <div className="card-surface p-4 flex items-center gap-3">
            <FileText className="h-8 w-8 text-sky-600" />
            <div>
              <p className="text-xs text-slate-500">Active Posts</p>
              <p className="text-xl font-extrabold text-slate-900">{stats.totalPosts}</p>
            </div>
          </div>
          <div className="card-surface p-4 flex items-center gap-3">
            <Target className="h-8 w-8 text-violet-600" />
            <div>
              <p className="text-xs text-slate-500">Goals (Completed)</p>
              <p className="text-xl font-extrabold text-slate-900">{stats.totalGoals} ({stats.completedGoals})</p>
            </div>
          </div>
          <div className="card-surface p-4 flex items-center gap-3">
            <AlertTriangle className="h-8 w-8 text-amber-600" />
            <div>
              <p className="text-xs text-slate-500">Pending Reports</p>
              <p className="text-xl font-extrabold text-slate-900">{stats.pendingReports}</p>
            </div>
          </div>
        </div>
      )}

      {/* Reported Posts Queue */}
      <section className="card-surface p-5 space-y-4">
        <h2 className="text-lg font-bold text-slate-900">Reported Posts Moderation</h2>
        {reports.length === 0 ? (
          <p className="text-sm text-slate-500">No reports submitted yet.</p>
        ) : (
          <div className="space-y-3">
            {reports.map((r) => (
              <div key={r.id} className="rounded-xl border border-slate-200 p-4 flex flex-wrap items-start justify-between gap-4">
                <div className="space-y-1 max-w-2xl">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                      r.status === 'PENDING' ? 'bg-amber-100 text-amber-800' : 'bg-slate-100 text-slate-700'
                    }`}>
                      {r.status}
                    </span>
                    <span className="text-xs font-bold text-slate-900">Reason: {r.reason}</span>
                    <span className="text-xs text-slate-500">Reported by @{r.reporterUsername}</span>
                  </div>
                  <p className="text-sm text-slate-700 bg-slate-50 rounded-lg p-2.5 border border-slate-100">
                    &ldquo;{r.postContent}&rdquo; — <span className="font-semibold">@{r.postAuthorUsername}</span>
                  </p>
                  {r.details && <p className="text-xs text-slate-500">Notes: {r.details}</p>}
                </div>

                {r.status === 'PENDING' && (
                  <div className="flex gap-2">
                    <button
                      onClick={() => handleResolveReport(r.id, 'DISMISS')}
                      className="btn-secondary py-1.5 px-3 text-xs"
                    >
                      <Check className="h-3.5 w-3.5" /> Dismiss
                    </button>
                    <button
                      onClick={() => handleResolveReport(r.id, 'REMOVE_POST')}
                      className="rounded-xl bg-rose-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-rose-700 flex items-center gap-1"
                    >
                      <Trash2 className="h-3.5 w-3.5" /> Remove Post
                    </button>
                  </div>
                )}
              </div>
            ))}
          </div>
        )}
      </section>

      {/* Registered Users Management */}
      <section className="card-surface p-5 space-y-4 overflow-x-auto">
        <h2 className="text-lg font-bold text-slate-900">Registered Users</h2>
        <table className="w-full text-left text-sm">
          <thead>
            <tr className="border-b border-slate-200 text-xs uppercase text-slate-500">
              <th className="py-2.5 pr-4">User</th>
              <th className="py-2.5 pr-4">Email</th>
              <th className="py-2.5 pr-4">Role</th>
              <th className="py-2.5 pr-4">Points / Streak</th>
              <th className="py-2.5 pr-4">Status</th>
              <th className="py-2.5">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {users.map((u) => (
              <tr key={u.id}>
                <td className="py-3 pr-4">
                  <p className="font-bold text-slate-900">{u.fullName}</p>
                  <p className="text-xs text-slate-500">@{u.username}</p>
                </td>
                <td className="py-3 pr-4 text-xs text-slate-600">{u.email}</td>
                <td className="py-3 pr-4">
                  <span className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${u.role === 'ADMIN' ? 'bg-violet-100 text-violet-800' : 'bg-slate-100 text-slate-700'}`}>
                    {u.role}
                  </span>
                </td>
                <td className="py-3 pr-4 text-xs text-slate-700">{u.points} pts · {u.currentStreak}d</td>
                <td className="py-3 pr-4">
                  <span className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${u.enabled ? 'bg-emerald-100 text-emerald-800' : 'bg-rose-100 text-rose-800'}`}>
                    {u.enabled ? 'Active' : 'Disabled'}
                  </span>
                </td>
                <td className="py-3 flex gap-2">
                  <button onClick={() => handleToggleUserEnabled(u)} className="btn-secondary py-1 px-2.5 text-xs">
                    {u.enabled ? 'Disable' : 'Enable'}
                  </button>
                  <button onClick={() => handleToggleRole(u)} className="btn-secondary py-1 px-2.5 text-xs">
                    Make {u.role === 'ADMIN' ? 'USER' : 'ADMIN'}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>

      {/* Platform Activity Feed */}
      <section className="card-surface p-5 space-y-3">
        <h2 className="text-lg font-bold text-slate-900">Recent Platform Activity</h2>
        <div className="space-y-2">
          {(dashboard?.recentActivity || []).map((a, idx) => (
            <div key={idx} className="flex items-center justify-between text-xs border-b border-slate-100 pb-2 last:border-0">
              <span className="text-slate-700">
                <span className="font-bold text-emerald-700 mr-2">[{a.type}]</span>
                {a.summary}
              </span>
              <span className="text-slate-400">{new Date(a.timestamp).toLocaleString()}</span>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
