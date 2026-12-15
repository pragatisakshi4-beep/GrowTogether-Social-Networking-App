import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ImagePlus, Sparkles, Send, Flame, Users, UserPlus, Check } from 'lucide-react';
import { aiApi, extractErrorMessage, postApi, userApi } from '../api/client';
import { PostCard } from '../components/PostCard';
import { Avatar } from '../components/Avatar';
import { StatusAlert } from '../components/StatusAlert';
import { useAuth } from '../context/AuthContext';

export function HomeFeedPage() {
  const { user } = useAuth();
  const [tab, setTab] = useState('feed'); // 'feed' | 'all'
  const [posts, setPosts] = useState([]);
  const [suggestions, setSuggestions] = useState([]);
  const [motivation, setMotivation] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  // Composer
  const [content, setContent] = useState('');
  const [category, setCategory] = useState('Engineering');
  const [tags, setTags] = useState('');
  const [imageFile, setImageFile] = useState(null);
  const [imagePreview, setImagePreview] = useState('');
  const [publishing, setPublishing] = useState(false);
  const [polishing, setPolishing] = useState(false);

  const loadFeed = async (currentTab = tab) => {
    setLoading(true);
    setError('');
    try {
      const data = currentTab === 'feed'
        ? await postApi.feed(0, 20)
        : await postApi.explore({ page: 0, size: 20 });
      setPosts(data.content || []);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadFeed(tab);
  }, [tab]);

  useEffect(() => {
    userApi.suggestions().then(setSuggestions).catch(() => {});
    aiApi.dailyMotivation({}).then(setMotivation).catch(() => {});
  }, []);

  const handleImageChange = (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setImageFile(file);
    setImagePreview(URL.createObjectURL(file));
  };

  const handlePolishWithAi = async () => {
    if (!content.trim()) {
      setError('Write a brief thought or milestone first, then Grow AI can polish it.');
      return;
    }
    setPolishing(true);
    setError('');
    try {
      const res = await aiApi.postAssist({ draft: content, category, tone: 'Professional & Inspiring' });
      setContent(res.content);
      if (res.items?.length) {
        setTags(res.items.map((t) => t.replace(/^#/, '')).join(', '));
      }
      setSuccess(`Post polished (${res.modeLabel})`);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setPolishing(false);
    }
  };

  const handleCreatePost = async (e) => {
    e.preventDefault();
    if (!content.trim()) return;
    setPublishing(true);
    setError('');
    setSuccess('');
    try {
      const created = await postApi.create({ content: content.trim(), category, tags, imageFile });
      setPosts((prev) => [created, ...prev]);
      setContent('');
      setTags('');
      setImageFile(null);
      setImagePreview('');
      setSuccess('Post published to your feed!');
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setPublishing(false);
    }
  };

  const handleFollowSuggestion = async (targetId) => {
    try {
      await userApi.follow(targetId);
      setSuggestions((prev) => prev.map((u) => (u.userId === targetId ? { ...u, followingByCurrentUser: true } : u)));
      loadFeed(tab);
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  return (
    <div className="grid gap-6 lg:grid-cols-12">
      {/* Main Feed Column */}
      <div className="lg:col-span-8 space-y-5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h1 className="text-2xl font-extrabold text-slate-900">Home Feed</h1>
            <p className="text-sm text-slate-500">Share milestones, learn from peers, and build momentum.</p>
          </div>
          <div className="inline-flex rounded-xl border border-slate-200 bg-white p-1">
            <button
              onClick={() => setTab('feed')}
              className={`rounded-lg px-3.5 py-1.5 text-xs font-semibold transition ${
                tab === 'feed' ? 'bg-emerald-600 text-white' : 'text-slate-600 hover:bg-slate-50'
              }`}
            >
              Following Feed
            </button>
            <button
              onClick={() => setTab('all')}
              className={`rounded-lg px-3.5 py-1.5 text-xs font-semibold transition ${
                tab === 'all' ? 'bg-emerald-600 text-white' : 'text-slate-600 hover:bg-slate-50'
              }`}
            >
              All Community
            </button>
          </div>
        </div>

        <StatusAlert type="error" message={error} onClose={() => setError('')} />
        <StatusAlert type="success" message={success} onClose={() => setSuccess('')} />

        {/* Create Post Card */}
        <form onSubmit={handleCreatePost} className="card-surface p-5 space-y-4">
          <div className="flex items-start gap-3">
            <Avatar name={user?.fullName || user?.username} src={user?.avatarUrl} size="md" />
            <textarea
              value={content}
              onChange={(e) => setContent(e.target.value)}
              rows={3}
              placeholder="Share a daily win, learning takeaway, or question with GrowTogether..."
              className="input-field"
              required
            />
          </div>

          {imagePreview && (
            <div className="relative">
              <img src={imagePreview} alt="Upload preview" className="max-h-64 w-full rounded-xl object-cover border border-slate-200" />
              <button
                type="button"
                onClick={() => { setImageFile(null); setImagePreview(''); }}
                className="absolute top-2 right-2 rounded-lg bg-slate-900/70 px-2.5 py-1 text-xs font-semibold text-white"
              >
                Remove
              </button>
            </div>
          )}

          <div className="grid gap-3 sm:grid-cols-2">
            <select value={category} onChange={(e) => setCategory(e.target.value)} className="input-field py-2 text-xs">
              <option>Engineering</option>
              <option>Career &amp; Learning</option>
              <option>Productivity</option>
              <option>Design</option>
              <option>AI &amp; Data</option>
              <option>Community</option>
            </select>
            <input
              type="text"
              value={tags}
              onChange={(e) => setTags(e.target.value)}
              placeholder="Tags (comma-separated, e.g. Java, React)"
              className="input-field py-2 text-xs"
            />
          </div>

          <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
            <div className="flex items-center gap-2">
              <label className="btn-secondary py-2 px-3 text-xs cursor-pointer">
                <ImagePlus className="h-4 w-4 text-emerald-600" />
                Add Image
                <input type="file" accept="image/*" onChange={handleImageChange} className="hidden" />
              </label>
              <button
                type="button"
                onClick={handlePolishWithAi}
                disabled={polishing}
                className="btn-secondary py-2 px-3 text-xs text-emerald-700 border-emerald-200 hover:bg-emerald-50"
              >
                <Sparkles className="h-4 w-4" />
                {polishing ? 'Polishing...' : 'Polish with Grow AI'}
              </button>
            </div>

            <button type="submit" disabled={publishing} className="btn-primary py-2 px-4 text-xs">
              <Send className="h-3.5 w-3.5" />
              {publishing ? 'Publishing...' : 'Publish Post'}
            </button>
          </div>
        </form>

        {/* Posts List */}
        {loading ? (
          <div className="card-surface p-8 text-center text-sm text-slate-500">Loading posts...</div>
        ) : posts.length === 0 ? (
          <div className="card-surface p-8 text-center space-y-2">
            <p className="font-semibold text-slate-800">No posts in your feed yet</p>
            <p className="text-sm text-slate-500">Follow peers or switch to &ldquo;All Community&rdquo; to explore posts.</p>
          </div>
        ) : (
          <div className="space-y-4">
            {posts.map((post) => (
              <PostCard
                key={post.id}
                post={post}
                onPostUpdated={(updated) => setPosts((prev) => prev.map((p) => (p.id === updated.id ? updated : p)))}
                onPostDeleted={(id) => setPosts((prev) => prev.filter((p) => p.id !== id))}
                onShared={(shared) => setPosts((prev) => [shared, ...prev])}
              />
            ))}
          </div>
        )}
      </div>

      {/* Right Rail */}
      <aside className="lg:col-span-4 space-y-5">
        {/* Daily AI Motivation */}
        {motivation && (
          <div className="card-surface p-5 bg-gradient-to-br from-emerald-600 to-teal-700 text-white border-0 space-y-3">
            <div className="flex items-center justify-between">
              <span className="inline-flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider text-emerald-100">
                <Sparkles className="h-3.5 w-3.5" /> Grow AI Daily Boost
              </span>
              <span className="rounded-full bg-white/15 px-2 py-0.5 text-[10px] font-semibold">
                {motivation.liveAi ? 'LIVE AI' : 'DEMO MODE'}
              </span>
            </div>
            <h3 className="font-bold text-base">{motivation.headline}</h3>
            <p className="text-xs leading-relaxed text-emerald-50">{motivation.content}</p>
            <Link
              to="/ai-assistant"
              className="inline-flex items-center gap-1 text-xs font-bold text-white underline underline-offset-4"
            >
              Open Grow AI Studio →
            </Link>
          </div>
        )}

        {/* Quick Stats */}
        <div className="card-surface p-5 space-y-3">
          <h3 className="text-sm font-bold text-slate-900 flex items-center gap-2">
            <Flame className="h-4 w-4 text-amber-500" /> Your Momentum
          </h3>
          <div className="grid grid-cols-2 gap-3">
            <div className="rounded-xl bg-slate-50 p-3 border border-slate-100">
              <p className="text-xs text-slate-500">Current Streak</p>
              <p className="text-xl font-extrabold text-slate-900">{user?.currentStreak || 0}d</p>
            </div>
            <div className="rounded-xl bg-slate-50 p-3 border border-slate-100">
              <p className="text-xs text-slate-500">Growth Points</p>
              <p className="text-xl font-extrabold text-emerald-700">{user?.points || 0}</p>
            </div>
          </div>
          <Link to="/goals" className="btn-secondary w-full text-xs">
            Log Daily Goal Progress
          </Link>
        </div>

        {/* Suggested Peers */}
        <div className="card-surface p-5 space-y-4">
          <h3 className="text-sm font-bold text-slate-900 flex items-center gap-2">
            <Users className="h-4 w-4 text-emerald-600" /> Peers to Follow
          </h3>
          {suggestions.length === 0 ? (
            <p className="text-xs text-slate-500">You&apos;re connected with all suggested members!</p>
          ) : (
            <div className="space-y-3">
              {suggestions.map((person) => (
                <div key={person.userId} className="flex items-center justify-between gap-2">
                  <Link to={`/profile/${person.username}`} className="flex items-center gap-2.5 min-w-0">
                    <Avatar name={person.fullName} src={person.avatarUrl} size="sm" />
                    <div className="min-w-0">
                      <p className="truncate text-xs font-bold text-slate-900 hover:text-emerald-700">
                        {person.fullName}
                      </p>
                      <p className="truncate text-[11px] text-slate-500">@{person.username}</p>
                    </div>
                  </Link>
                  <button
                    onClick={() => handleFollowSuggestion(person.userId)}
                    disabled={person.followingByCurrentUser}
                    className="btn-secondary py-1.5 px-2.5 text-xs shrink-0"
                  >
                    {person.followingByCurrentUser ? (
                      <>
                        <Check className="h-3.5 w-3.5 text-emerald-600" /> Following
                      </>
                    ) : (
                      <>
                        <UserPlus className="h-3.5 w-3.5" /> Follow
                      </>
                    )}
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>
      </aside>
    </div>
  );
}
