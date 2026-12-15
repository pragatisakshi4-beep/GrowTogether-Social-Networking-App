import { useEffect, useState } from 'react';
import { Sparkles, Target, Compass, Flame, BookOpen, PenTool, Bot, PlusCircle, Send } from 'lucide-react';
import { aiApi, extractErrorMessage, goalApi, postApi } from '../api/client';
import { StatusAlert } from '../components/StatusAlert';

const TOOLS = [
  { id: 'goals', label: 'Goal Suggestions', icon: Target },
  { id: 'skills', label: 'Skill Recommendations', icon: Compass },
  { id: 'motivation', label: 'Daily Motivation', icon: Flame },
  { id: 'plan', label: 'Learning Plan', icon: BookOpen },
  { id: 'coach', label: 'Goal Progress Coach', icon: Bot },
  { id: 'post', label: 'Post Writing Assistant', icon: PenTool },
];

export function AiAssistantPage() {
  const [activeTool, setActiveTool] = useState('goals');
  const [status, setStatus] = useState(null);
  const [goals, setGoals] = useState([]);
  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  // Inputs
  const [interests, setInterests] = useState('Java, Spring Boot, React, Applied AI');
  const [level, setLevel] = useState('Intermediate');
  const [hours, setHours] = useState('6 hours/week');
  const [skills, setSkills] = useState('Java, SQL, REST APIs');
  const [careerTarget, setCareerTarget] = useState('Senior Full-Stack AI Engineer');
  const [mood, setMood] = useState('Focused');
  const [focusArea, setFocusArea] = useState('Consistent Daily Building');
  const [topic, setTopic] = useState('Spring Security + React Full-Stack');
  const [durationWeeks, setDurationWeeks] = useState('4');
  const [selectedGoalId, setSelectedGoalId] = useState('');
  const [draft, setDraft] = useState('Completed JWT authentication and unit tests for my project today.');
  const [tone, setTone] = useState('Professional & Inspiring');
  const [category, setCategory] = useState('Engineering');

  useEffect(() => {
    aiApi.status().then(setStatus).catch(() => {});
    goalApi.list().then((g) => {
      setGoals(g);
      if (g.length > 0) setSelectedGoalId(String(g[0].id));
    }).catch(() => {});
  }, []);

  const runTool = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    setSuccess('');
    try {
      let res;
      if (activeTool === 'goals') {
        res = await aiApi.suggestGoals({ interests, currentLevel: level, timeAvailablePerWeek: hours });
      } else if (activeTool === 'skills') {
        res = await aiApi.recommendSkills({ interests, currentSkills: skills, careerTarget });
      } else if (activeTool === 'motivation') {
        res = await aiApi.dailyMotivation({ mood, focusArea });
      } else if (activeTool === 'plan') {
        res = await aiApi.learningPlan({ topic, durationWeeks, level });
      } else if (activeTool === 'coach') {
        res = await aiApi.goalCoach({ goalId: selectedGoalId ? Number(selectedGoalId) : null });
      } else {
        res = await aiApi.postAssist({ draft, tone, category });
      }
      setResult(res);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  const handleSaveSuggestedGoal = async (title) => {
    try {
      await goalApi.create({
        title: title.slice(0, 175),
        description: 'Added from Grow AI Assistant suggestions',
        category: 'Learning',
        targetValue: 14,
        unit: 'sessions',
      });
      setSuccess(`Saved "${title.slice(0, 45)}..." to your Goals Dashboard!`);
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handlePublishPolishedPost = async () => {
    if (!result?.content) return;
    try {
      await postApi.create({
        content: result.content,
        category,
        tags: (result.items || []).map((t) => t.replace(/^#/, '')).join(', '),
      });
      setSuccess('Polished post published directly to your GrowTogether feed!');
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-extrabold text-slate-900 flex items-center gap-2">
            <Sparkles className="h-6 w-6 text-emerald-600" /> Grow AI Assistant
          </h1>
          <p className="text-sm text-slate-500">
            Personalized goals, skill roadmaps, daily motivation, learning plans, and post writing assistance.
          </p>
        </div>

        {status && (
          <span
            className={`rounded-full px-3.5 py-1.5 text-xs font-bold border ${
              status.liveAiConfigured
                ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
                : 'bg-amber-50 text-amber-800 border-amber-200'
            }`}
          >
            {status.liveAiConfigured ? `LIVE AI (${status.provider})` : 'DEMO MODE (Simulated AI)'}
          </span>
        )}
      </div>

      {status && !status.liveAiConfigured && (
        <StatusAlert
          type="warning"
          message={status.notice}
        />
      )}

      <StatusAlert type="error" message={error} onClose={() => setError('')} />
      <StatusAlert type="success" message={success} onClose={() => setSuccess('')} />

      <div className="grid gap-6 lg:grid-cols-12">
        {/* Tool Selector */}
        <div className="lg:col-span-4 space-y-2">
          <div className="card-surface p-3 space-y-1">
            {TOOLS.map((tool) => {
              const Icon = tool.icon;
              return (
                <button
                  key={tool.id}
                  onClick={() => { setActiveTool(tool.id); setResult(null); }}
                  className={`flex w-full items-center gap-3 rounded-xl px-3.5 py-2.5 text-sm font-semibold transition ${
                    activeTool === tool.id
                      ? 'bg-emerald-600 text-white shadow-sm'
                      : 'text-slate-700 hover:bg-slate-100'
                  }`}
                >
                  <Icon className="h-4 w-4" />
                  {tool.label}
                </button>
              );
            })}
          </div>
        </div>

        {/* Input & Output Panel */}
        <div className="lg:col-span-8 space-y-5">
          <form onSubmit={runTool} className="card-surface p-6 space-y-4">
            {activeTool === 'goals' && (
              <>
                <h2 className="text-lg font-bold text-slate-900">Suggest Personalized Learning Goals</h2>
                <div className="grid gap-4 sm:grid-cols-2">
                  <div className="sm:col-span-2">
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Your Interests</label>
                    <input value={interests} onChange={(e) => setInterests(e.target.value)} className="input-field" />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Current Level</label>
                    <select value={level} onChange={(e) => setLevel(e.target.value)} className="input-field">
                      <option>Beginner</option>
                      <option>Intermediate</option>
                      <option>Advanced</option>
                    </select>
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Weekly Time Available</label>
                    <input value={hours} onChange={(e) => setHours(e.target.value)} className="input-field" />
                  </div>
                </div>
              </>
            )}

            {activeTool === 'skills' && (
              <>
                <h2 className="text-lg font-bold text-slate-900">Recommend Skills Based on Interests</h2>
                <div className="space-y-3">
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Interests</label>
                    <input value={interests} onChange={(e) => setInterests(e.target.value)} className="input-field" />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Current Skills</label>
                    <input value={skills} onChange={(e) => setSkills(e.target.value)} className="input-field" />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Career Target</label>
                    <input value={careerTarget} onChange={(e) => setCareerTarget(e.target.value)} className="input-field" />
                  </div>
                </div>
              </>
            )}

            {activeTool === 'motivation' && (
              <>
                <h2 className="text-lg font-bold text-slate-900">Generate Daily Motivational Message</h2>
                <div className="grid gap-4 sm:grid-cols-2">
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Current Mindset</label>
                    <input value={mood} onChange={(e) => setMood(e.target.value)} className="input-field" />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Focus Area</label>
                    <input value={focusArea} onChange={(e) => setFocusArea(e.target.value)} className="input-field" />
                  </div>
                </div>
              </>
            )}

            {activeTool === 'plan' && (
              <>
                <h2 className="text-lg font-bold text-slate-900">Create a Structured Learning Plan</h2>
                <div className="grid gap-4 sm:grid-cols-2">
                  <div className="sm:col-span-2">
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Topic or Goal</label>
                    <input required value={topic} onChange={(e) => setTopic(e.target.value)} className="input-field" />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Duration (Weeks)</label>
                    <input value={durationWeeks} onChange={(e) => setDurationWeeks(e.target.value)} className="input-field" />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Level</label>
                    <select value={level} onChange={(e) => setLevel(e.target.value)} className="input-field">
                      <option>Beginner</option>
                      <option>Intermediate</option>
                      <option>Advanced</option>
                    </select>
                  </div>
                </div>
              </>
            )}

            {activeTool === 'coach' && (
              <>
                <h2 className="text-lg font-bold text-slate-900">Goal Progress Coach</h2>
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">Select Active Goal</label>
                  <select value={selectedGoalId} onChange={(e) => setSelectedGoalId(e.target.value)} className="input-field">
                    {goals.length === 0 && <option value="">No goals yet — general coaching</option>}
                    {goals.map((g) => (
                      <option key={g.id} value={g.id}>
                        {g.title} ({g.progressPercent}% · {g.streakCount}d streak)
                      </option>
                    ))}
                  </select>
                </div>
              </>
            )}

            {activeTool === 'post' && (
              <>
                <h2 className="text-lg font-bold text-slate-900">Post Writing Assistant</h2>
                <div className="space-y-3">
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Rough Draft or Key Points</label>
                    <textarea
                      required
                      rows={3}
                      value={draft}
                      onChange={(e) => setDraft(e.target.value)}
                      className="input-field"
                    />
                  </div>
                  <div className="grid gap-3 sm:grid-cols-2">
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">Tone</label>
                      <select value={tone} onChange={(e) => setTone(e.target.value)} className="input-field">
                        <option>Professional &amp; Inspiring</option>
                        <option>Concise &amp; Technical</option>
                        <option>Reflective &amp; Encouraging</option>
                      </select>
                    </div>
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">Category</label>
                      <select value={category} onChange={(e) => setCategory(e.target.value)} className="input-field">
                        <option>Engineering</option>
                        <option>Career &amp; Learning</option>
                        <option>Productivity</option>
                        <option>AI &amp; Data</option>
                      </select>
                    </div>
                  </div>
                </div>
              </>
            )}

            <button type="submit" disabled={loading} className="btn-primary">
              <Sparkles className="h-4 w-4" />
              {loading ? 'Generating with Grow AI...' : 'Generate Response'}
            </button>
          </form>

          {/* AI Response Card */}
          {result && (
            <div className="card-surface p-6 space-y-4 border-emerald-200 bg-gradient-to-b from-emerald-50/40 to-white">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h3 className="text-lg font-extrabold text-slate-900">{result.headline}</h3>
                <span
                  className={`rounded-full px-3 py-0.5 text-[11px] font-bold ${
                    result.liveAi ? 'bg-emerald-100 text-emerald-800' : 'bg-amber-100 text-amber-800'
                  }`}
                >
                  {result.modeLabel}
                </span>
              </div>

              <p className="whitespace-pre-line text-sm leading-relaxed text-slate-800">{result.content}</p>

              {result.items?.length > 0 && (
                <div className="space-y-2">
                  {result.items.map((item, idx) => (
                    <div
                      key={idx}
                      className="flex items-center justify-between gap-3 rounded-xl bg-white p-3 border border-slate-200 text-sm text-slate-700"
                    >
                      <span>{item}</span>
                      {activeTool === 'goals' && (
                        <button
                          onClick={() => handleSaveSuggestedGoal(item)}
                          className="btn-secondary py-1 px-2.5 text-xs shrink-0 text-emerald-700 border-emerald-200"
                        >
                          <PlusCircle className="h-3.5 w-3.5" /> Save Goal
                        </button>
                      )}
                    </div>
                  ))}
                </div>
              )}

              {activeTool === 'post' && (
                <div className="pt-1">
                  <button onClick={handlePublishPolishedPost} className="btn-primary text-xs">
                    <Send className="h-3.5 w-3.5" /> Publish Directly to Feed
                  </button>
                </div>
              )}

              {result.disclaimer && (
                <p className="text-xs text-slate-500 border-t border-slate-200 pt-3 italic">
                  {result.disclaimer}
                </p>
              )}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
