import { useEffect, useState } from 'react';
import { Bell, CheckCheck, Clock } from 'lucide-react';
import { extractErrorMessage, notificationApi } from '../api/client';
import { StatusAlert } from '../components/StatusAlert';

export function NotificationsPage() {
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const load = async () => {
    setLoading(true);
    try {
      const data = await notificationApi.list(0, 40);
      setItems(data.content || []);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const handleMarkRead = async (id) => {
    try {
      const updated = await notificationApi.markRead(id);
      setItems((prev) => prev.map((n) => (n.id === id ? updated : n)));
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleMarkAll = async () => {
    try {
      await notificationApi.markAllRead();
      setItems((prev) => prev.map((n) => ({ ...n, read: true })));
      setSuccess('All notifications marked as read.');
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleCheckReminders = async () => {
    try {
      const created = await notificationApi.checkReminders();
      if (created.length > 0) {
        setItems((prev) => [...created, ...prev]);
        setSuccess(`Generated ${created.length} upcoming goal deadline reminder(s).`);
      } else {
        setSuccess('No active goals due within the next 3 days.');
      }
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-extrabold text-slate-900">Notifications</h1>
          <p className="text-sm text-slate-500">Stay updated on followers, likes, comments, messages, and goal reminders.</p>
        </div>
        <div className="flex gap-2">
          <button onClick={handleCheckReminders} className="btn-secondary text-xs">
            <Clock className="h-4 w-4" /> Check Goal Reminders
          </button>
          <button onClick={handleMarkAll} className="btn-primary text-xs">
            <CheckCheck className="h-4 w-4" /> Mark All Read
          </button>
        </div>
      </div>

      <StatusAlert type="error" message={error} onClose={() => setError('')} />
      <StatusAlert type="success" message={success} onClose={() => setSuccess('')} />

      <div className="card-surface divide-y divide-slate-100">
        {loading ? (
          <div className="p-8 text-center text-sm text-slate-500">Loading notifications...</div>
        ) : items.length === 0 ? (
          <div className="p-8 text-center text-sm text-slate-500 space-y-2">
            <Bell className="h-7 w-7 text-slate-300 mx-auto" />
            <p>You&apos;re all caught up!</p>
          </div>
        ) : (
          items.map((n) => (
            <div
              key={n.id}
              className={`flex items-start justify-between gap-4 p-4 transition ${
                n.read ? 'bg-white' : 'bg-emerald-50/50'
              }`}
            >
              <div className="space-y-1">
                <div className="flex items-center gap-2">
                  <span className="rounded-full bg-slate-100 px-2 py-0.5 text-[10px] font-bold text-slate-700">
                    {n.type}
                  </span>
                  <p className="text-sm font-bold text-slate-900">{n.title}</p>
                  {!n.read && <span className="h-2 w-2 rounded-full bg-emerald-600" />}
                </div>
                <p className="text-sm text-slate-600">{n.message}</p>
                <p className="text-[11px] text-slate-400">{new Date(n.createdAt).toLocaleString()}</p>
              </div>
              {!n.read && (
                <button
                  onClick={() => handleMarkRead(n.id)}
                  className="btn-secondary py-1 px-2.5 text-xs shrink-0"
                >
                  Mark Read
                </button>
              )}
            </div>
          ))
        )}
      </div>
    </div>
  );
}
