import { useEffect, useState } from 'react';
import {
  Target,
  Plus,
  Flame,
  Trophy,
  Award,
  Sparkles,
  CheckCircle2,
  Trash2,
  TrendingUp,
} from 'lucide-react';
import { aiApi, extractErrorMessage, goalApi } from '../api/client';
import { StatusAlert } from '../components/StatusAlert';
import { useAuth } from '../context/AuthContext';

export function GoalsDashboardPage() {
  const { refreshUser } = useAuth();
  const [goals, setGoals] = useState([]);
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  // Create Goal Form
  const [showCreate, setShowCreate] = useState(false);
  const [newGoal, setNewGoal] = useState({
    title: '',
    description: '',
    category: 'Learning',
    targetValue: 10,
    unit: 'sessions',
    deadline: '',
  });

  // Log Progress Form per Goal
  const [loggingGoalId, setLoggingGoalId] = useState(null);
  const [logForm, setLogForm] = useState({ progressDelta: 1, activityNote: '' });

  // AI Coaching response
  const [aiAdvice, setAiAdvice] = useState(null);
  const [coachingLoading, setCoachingLoading] = useState(false);

  const loadData = async () => {
    setLoading(true);
    setError('');
    try {
      const [gList, rData] = await Promise.all([goalApi.list(), goalApi.report()]);
      setGoals(gList);
      setReport(rData);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleCreateGoal = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await goalApi.create({
        ...newGoal,
        targetValue: Number(newGoal.targetValue),
        deadline: newGoal.deadline || null,
      });
      setShowCreate(false);
      setNewGoal({ title: '', description: '', category: 'Learning', targetValue: 10, unit: 'sessions', deadline: '' });
      setSuccess('New personal goal created!');
      await loadData();
      await refreshUser();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleLogProgress = async (e, goalId) => {
    e.preventDefault();
    setError('');
    try {
      const updated = await goalApi.logProgress(goalId, {
        progressDelta: Number(logForm.progressDelta),
        activityNote: logForm.activityNote,
      });
      setLoggingGoalId(null);
      setLogForm({ progressDelta: 1, activityNote: '' });
      setSuccess(
        updated.status === 'COMPLETED'
          ? `Goal "${updated.title}" completed 100%! +100 points awarded.`
          : 'Daily activity logged and streak updated!'
      );
      await loadData();
      await refreshUser();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleCompleteGoal = async (goal) => {
    try {
      const remaining = Math.max(1, goal.targetValue - goal.currentValue);
      await goalApi.logProgress(goal.id, {
        progressDelta: remaining,
        activityNote: 'Completed final milestone!',
      });
      setSuccess(`Congratulations on completing "${goal.title}"!`);
      await loadData();
      await refreshUser();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleDeleteGoal = async (goalId) => {
    try {
      await goalApi.remove(goalId);
      setSuccess('Goal removed.');
      await loadData();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleGetCoachTips = async (goalId) => {
    setCoachingLoading(true);
    try {
      const res = await aiApi.goalCoach({ goalId });
      setAiAdvice(res);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setCoachingLoading(false);
    }
  };

  const maxActivityUnits = Math.max(1, ...(report?.last14DaysActivity || []).map((d) => d.progressUnits));

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-extrabold text-slate-900">Goals &amp; Progress Dashboard</h1>
          <p className="text-sm text-slate-500">Track milestones, log daily habits, build streaks, and earn badges.</p>
        </div>
        <button onClick={() => setShowCreate(!showCreate)} className="btn-primary">
          <Plus className="h-4 w-4" /> Create Goal
        </button>
      </div>

      <StatusAlert type="error" message={error} onClose={() => setError('')} />
      <StatusAlert type="success" message={success} onClose={() => setSuccess('')} />

      {/* Progress Summary KPIs */}
      {report && (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <div className="card-surface p-4 flex items-center gap-3">
            <div className="h-11 w-11 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center">
              <Target className="h-5 w-5" />
            </div>
            <div>
              <p className="text-xs text-slate-500">Active / Completed</p>
              <p className="text-xl font-extrabold text-slate-900">
                {report.activeGoals} / {report.completedGoals}
              </p>
            </div>
          </div>

          <div className="card-surface p-4 flex items-center gap-3">
            <div className="h-11 w-11 rounded-xl bg-amber-50 text-amber-600 flex items-center justify-center">
              <Flame className="h-5 w-5" />
            </div>
            <div>
              <p className="text-xs text-slate-500">Current / Best Streak</p>
              <p className="text-xl font-extrabold text-slate-900">
                {report.currentStreak}d / {report.longestStreak}d
              </p>
            </div>
          </div>

          <div className="card-surface p-4 flex items-center gap-3">
            <div className="h-11 w-11 rounded-xl bg-sky-50 text-sky-600 flex items-center justify-center">
              <TrendingUp className="h-5 w-5" />
            </div>
            <div>
              <p className="text-xs text-slate-500">Avg Completion</p>
              <p className="text-xl font-extrabold text-slate-900">{report.averageCompletionPercent}%</p>
            </div>
          </div>

          <div className="card-surface p-4 flex items-center gap-3">
            <div className="h-11 w-11 rounded-xl bg-violet-50 text-violet-600 flex items-center justify-center">
              <Trophy className="h-5 w-5" />
            </div>
            <div>
              <p className="text-xs text-slate-500">Points &amp; Badges</p>
              <p className="text-xl font-extrabold text-slate-900">
                {report.totalPoints} pts · {report.earnedBadgesCount}
              </p>
            </div>
          </div>
        </div>
      )}

      {/* Create Goal Modal/Panel */}
      {showCreate && (
        <form onSubmit={handleCreateGoal} className="card-surface p-6 space-y-4">
          <h2 className="text-lg font-bold text-slate-900">Create New Personal Goal</h2>
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <label className="block text-xs font-semibold text-slate-700 mb-1">Goal Title</label>
              <input
                required
                value={newGoal.title}
                onChange={(e) => setNewGoal({ ...newGoal, title: e.target.value })}
                placeholder="e.g., Build 5 Full-Stack Micro-Projects"
                className="input-field"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Category</label>
              <select
                value={newGoal.category}
                onChange={(e) => setNewGoal({ ...newGoal, category: e.target.value })}
                className="input-field"
              >
                <option>Learning</option>
                <option>Engineering</option>
                <option>Career</option>
                <option>Reading</option>
                <option>Health &amp; Focus</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Target Deadline</label>
              <input
                type="date"
                value={newGoal.deadline}
                onChange={(e) => setNewGoal({ ...newGoal, deadline: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Target Value</label>
              <input
                type="number"
                min={1}
                required
                value={newGoal.targetValue}
                onChange={(e) => setNewGoal({ ...newGoal, targetValue: e.target.value })}
                className="input-field"
              />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Unit (e.g. sessions, chapters, hours)</label>
              <input
                required
                value={newGoal.unit}
                onChange={(e) => setNewGoal({ ...newGoal, unit: e.target.value })}
                className="input-field"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="block text-xs font-semibold text-slate-700 mb-1">Description</label>
              <textarea
                rows={2}
                value={newGoal.description}
                onChange={(e) => setNewGoal({ ...newGoal, description: e.target.value })}
                placeholder="Why this goal matters and your daily plan..."
                className="input-field"
              />
            </div>
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setShowCreate(false)} className="btn-secondary">Cancel</button>
            <button type="submit" className="btn-primary">Save Goal</button>
          </div>
        </form>
      )}

      {/* AI Goal Coach Banner */}
      {aiAdvice && (
        <div className="card-surface p-5 bg-emerald-50/70 border-emerald-200 space-y-2">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-emerald-800 flex items-center gap-1.5">
              <Sparkles className="h-4 w-4" /> {aiAdvice.headline} ({aiAdvice.modeLabel})
            </span>
            <button onClick={() => setAiAdvice(null)} className="text-xs font-semibold text-slate-500">Close</button>
          </div>
          <p className="text-sm text-slate-700">{aiAdvice.content}</p>
          <ul className="list-disc pl-5 text-xs text-slate-700 space-y-1">
            {(aiAdvice.items || []).map((item, idx) => (
              <li key={idx}>{item}</li>
            ))}
          </ul>
          <p className="text-[11px] text-slate-500 italic">{aiAdvice.disclaimer}</p>
        </div>
      )}

      {/* Goals List + Progress Report Chart & Badges */}
      <div className="grid gap-6 lg:grid-cols-12">
        <div className="lg:col-span-8 space-y-4">
          {loading ? (
            <div className="card-surface p-8 text-center text-sm text-slate-500">Loading goals...</div>
          ) : goals.length === 0 ? (
            <div className="card-surface p-8 text-center space-y-2">
              <p className="font-bold text-slate-800">No goals created yet</p>
              <p className="text-sm text-slate-500">Click &ldquo;Create Goal&rdquo; above to start tracking your growth.</p>
            </div>
          ) : (
            goals.map((goal) => (
              <div key={goal.id} className="card-surface p-5 space-y-4">
                <div className="flex flex-wrap items-start justify-between gap-2">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <h3 className="text-base font-bold text-slate-900">{goal.title}</h3>
                      <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-semibold text-slate-700">
                        {goal.category}
                      </span>
                      <span
                        className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                          goal.status === 'COMPLETED'
                            ? 'bg-emerald-100 text-emerald-800'
                            : 'bg-sky-100 text-sky-800'
                        }`}
                      >
                        {goal.status}
                      </span>
                    </div>
                    {goal.description && <p className="text-sm text-slate-600 mt-1">{goal.description}</p>}
                  </div>

                  <button
                    onClick={() => handleDeleteGoal(goal.id)}
                    className="rounded-lg p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600"
                    title="Delete goal"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>

                {/* Progress Bar */}
                <div className="space-y-1.5">
                  <div className="flex justify-between text-xs font-semibold">
                    <span className="text-slate-700">
                      {goal.currentValue} / {goal.targetValue} {goal.unit}
                    </span>
                    <span className="text-emerald-700">{goal.progressPercent}%</span>
                  </div>
                  <div className="h-2.5 w-full rounded-full bg-slate-200 overflow-hidden">
                    <div
                      className={`h-full rounded-full transition-all ${
                        goal.status === 'COMPLETED' ? 'bg-emerald-600' : 'bg-emerald-500'
                      }`}
                      style={{ width: `${goal.progressPercent}%` }}
                    />
                  </div>
                  <div className="flex flex-wrap justify-between text-[11px] text-slate-500 pt-0.5">
                    <span className="flex items-center gap-1">
                      <Flame className="h-3.5 w-3.5 text-amber-500" /> Goal streak: {goal.streakCount} days
                    </span>
                    <span>{goal.deadline ? `Deadline: ${goal.deadline}` : 'No deadline set'}</span>
                  </div>
                </div>

                {/* Action buttons */}
                <div className="flex flex-wrap gap-2 pt-1">
                  {goal.status !== 'COMPLETED' && (
                    <>
                      <button
                        onClick={() => setLoggingGoalId(loggingGoalId === goal.id ? null : goal.id)}
                        className="btn-primary py-1.5 px-3 text-xs"
                      >
                        Log Daily Activity
                      </button>
                      <button
                        onClick={() => handleCompleteGoal(goal)}
                        className="btn-secondary py-1.5 px-3 text-xs"
                      >
                        <CheckCircle2 className="h-3.5 w-3.5 text-emerald-600" /> Mark Complete
                      </button>
                    </>
                  )}
                  <button
                    onClick={() => handleGetCoachTips(goal.id)}
                    disabled={coachingLoading}
                    className="btn-secondary py-1.5 px-3 text-xs text-emerald-700 border-emerald-200"
                  >
                    <Sparkles className="h-3.5 w-3.5" /> AI Coaching Tip
                  </button>
                </div>

                {/* Log progress inline form */}
                {loggingGoalId === goal.id && (
                  <form onSubmit={(e) => handleLogProgress(e, goal.id)} className="rounded-xl bg-slate-50 p-3.5 border border-slate-200 space-y-3">
                    <div className="grid gap-3 sm:grid-cols-3">
                      <div>
                        <label className="block text-[11px] font-semibold text-slate-700 mb-1">
                          Increment ({goal.unit})
                        </label>
                        <input
                          type="number"
                          min={1}
                          required
                          value={logForm.progressDelta}
                          onChange={(e) => setLogForm({ ...logForm, progressDelta: e.target.value })}
                          className="input-field py-2 text-xs bg-white"
                        />
                      </div>
                      <div className="sm:col-span-2">
                        <label className="block text-[11px] font-semibold text-slate-700 mb-1">
                          What did you accomplish today?
                        </label>
                        <input
                          type="text"
                          required
                          value={logForm.activityNote}
                          onChange={(e) => setLogForm({ ...logForm, activityNote: e.target.value })}
                          placeholder="e.g., Built REST controller + JUnit tests"
                          className="input-field py-2 text-xs bg-white"
                        />
                      </div>
                    </div>
                    <div className="flex justify-end gap-2">
                      <button type="button" onClick={() => setLoggingGoalId(null)} className="btn-secondary py-1.5 px-3 text-xs">
                        Cancel
                      </button>
                      <button type="submit" className="btn-primary py-1.5 px-3 text-xs">
                        Save Log
                      </button>
                    </div>
                  </form>
                )}

                {/* Recent activity logs */}
                {goal.recentLogs?.length > 0 && (
                  <div className="border-t border-slate-100 pt-2.5 space-y-1">
                    <p className="text-[11px] font-bold text-slate-500 uppercase tracking-wider">Recent Activity</p>
                    {goal.recentLogs.slice(0, 3).map((l) => (
                      <p key={l.id} className="text-xs text-slate-600">
                        <span className="font-semibold text-emerald-700">+{l.progressDelta} {goal.unit}</span> · {l.activityNote}{' '}
                        <span className="text-slate-400">({l.loggedDate})</span>
                      </p>
                    ))}
                  </div>
                )}
              </div>
            ))
          )}
        </div>

        {/* Right column: 14-day chart + Badges */}
        <div className="lg:col-span-4 space-y-5">
          {report && (
            <div className="card-surface p-5 space-y-3">
              <h3 className="text-sm font-bold text-slate-900">14-Day Activity Report</h3>
              <div className="flex items-end gap-1.5 h-28 pt-2">
                {report.last14DaysActivity.map((pt) => {
                  const pct = Math.max(8, Math.round((pt.progressUnits / maxActivityUnits) * 100));
                  return (
                    <div key={pt.date} className="flex-1 flex flex-col items-center gap-1" title={`${pt.date}: ${pt.progressUnits} units`}>
                      <div className="w-full bg-slate-100 rounded-t-md h-20 flex items-end overflow-hidden">
                        <div
                          className={`w-full rounded-t-md ${pt.progressUnits > 0 ? 'bg-emerald-500' : 'bg-slate-200'}`}
                          style={{ height: `${pt.progressUnits > 0 ? pct : 6}%` }}
                        />
                      </div>
                      <span className="text-[9px] text-slate-400">{pt.date.slice(8)}</span>
                    </div>
                  );
                })}
              </div>
              <p className="text-xs text-slate-500">Daily logged units over the past two weeks.</p>
            </div>
          )}

          {report && (
            <div className="card-surface p-5 space-y-3">
              <h3 className="text-sm font-bold text-slate-900 flex items-center gap-2">
                <Award className="h-4 w-4 text-amber-500" /> Achievement Badges
              </h3>
              <div className="space-y-2.5">
                {report.badges.map((b) => (
                  <div
                    key={b.id}
                    className={`rounded-xl p-3 border ${
                      b.earned
                        ? 'bg-emerald-50/70 border-emerald-200'
                        : 'bg-slate-50 border-slate-200 opacity-65'
                    }`}
                  >
                    <div className="flex items-center justify-between">
                      <span className="text-xs font-bold text-slate-900">{b.name}</span>
                      <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full ${b.earned ? 'bg-emerald-600 text-white' : 'bg-slate-200 text-slate-600'}`}>
                        {b.earned ? 'Earned' : `+${b.pointsReward} pts`}
                      </span>
                    </div>
                    <p className="text-[11px] text-slate-600 mt-0.5">{b.description}</p>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
