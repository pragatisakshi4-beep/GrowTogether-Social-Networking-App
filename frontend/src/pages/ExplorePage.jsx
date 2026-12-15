import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Search, UserPlus, UserMinus, Flame } from 'lucide-react';
import { extractErrorMessage, postApi, userApi } from '../api/client';
import { Avatar } from '../components/Avatar';
import { PostCard } from '../components/PostCard';
import { StatusAlert } from '../components/StatusAlert';

const CATEGORIES = ['ALL', 'Engineering', 'Career & Learning', 'Productivity', 'Design', 'AI & Data', 'Community'];

export function ExplorePage() {
  const [query, setQuery] = useState('');
  const [category, setCategory] = useState('ALL');
  const [users, setUsers] = useState([]);
  const [posts, setPosts] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const runSearch = async (searchText = query, cat = category) => {
    setLoading(true);
    setError('');
    try {
      const [uData, pData] = await Promise.all([
        userApi.search(searchText, 0, 8),
        postApi.explore({ q: searchText || undefined, category: cat, page: 0, size: 20 }),
      ]);
      setUsers(uData.content || []);
      setPosts(pData.content || []);
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    runSearch('', category);
  }, [category]);

  const handleSubmit = (e) => {
    e.preventDefault();
    runSearch(query, category);
  };

  const toggleFollow = async (target) => {
    try {
      if (target.followingByCurrentUser) {
        await userApi.unfollow(target.userId);
      } else {
        await userApi.follow(target.userId);
      }
      setUsers((prev) =>
        prev.map((u) => (u.userId === target.userId ? { ...u, followingByCurrentUser: !u.followingByCurrentUser } : u))
      );
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-extrabold text-slate-900">Explore Community</h1>
        <p className="text-sm text-slate-500">Discover learners, skills, and trending knowledge posts.</p>
      </div>

      <StatusAlert type="error" message={error} onClose={() => setError('')} />

      {/* Search & Filter Bar */}
      <form onSubmit={handleSubmit} className="card-surface p-4 flex flex-wrap gap-3 items-center">
        <div className="relative flex-1 min-w-[220px]">
          <Search className="h-4 w-4 text-slate-400 absolute left-3.5 top-3" />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search people, skills, tags, or post topics..."
            className="input-field pl-10"
          />
        </div>
        <button type="submit" className="btn-primary">
          Search
        </button>
      </form>

      <div className="flex flex-wrap gap-2">
        {CATEGORIES.map((cat) => (
          <button
            key={cat}
            onClick={() => setCategory(cat)}
            className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
              category === cat
                ? 'bg-emerald-600 text-white'
                : 'bg-white border border-slate-200 text-slate-600 hover:bg-slate-50'
            }`}
          >
            {cat}
          </button>
        ))}
      </div>

      {/* People Results */}
      <section className="space-y-3">
        <h2 className="text-base font-bold text-slate-900">People</h2>
        {users.length === 0 ? (
          <div className="card-surface p-6 text-sm text-slate-500">No matching users found.</div>
        ) : (
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            {users.map((u) => (
              <div key={u.userId} className="card-surface p-4 flex flex-col justify-between gap-3">
                <Link to={`/profile/${u.username}`} className="flex items-center gap-3">
                  <Avatar name={u.fullName} src={u.avatarUrl} size="md" />
                  <div className="min-w-0">
                    <p className="truncate text-sm font-bold text-slate-900 hover:text-emerald-700">{u.fullName}</p>
                    <p className="truncate text-xs text-slate-500">@{u.username}</p>
                  </div>
                </Link>
                <p className="text-xs text-slate-600 line-clamp-2">{u.headline || 'GrowTogether learner'}</p>
                <div className="flex items-center justify-between pt-1">
                  <span className="inline-flex items-center gap-1 text-[11px] font-semibold text-amber-700">
                    <Flame className="h-3.5 w-3.5 text-amber-500" /> {u.currentStreak}d
                  </span>
                  <button
                    onClick={() => toggleFollow(u)}
                    className={`rounded-lg px-3 py-1.5 text-xs font-semibold flex items-center gap-1 transition ${
                      u.followingByCurrentUser
                        ? 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                        : 'bg-emerald-600 text-white hover:bg-emerald-700'
                    }`}
                  >
                    {u.followingByCurrentUser ? <><UserMinus className="h-3.5 w-3.5" /> Unfollow</> : <><UserPlus className="h-3.5 w-3.5" /> Follow</>}
                  </button>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>

      {/* Posts Results */}
      <section className="space-y-4">
        <h2 className="text-base font-bold text-slate-900">Community Posts</h2>
        {loading ? (
          <div className="card-surface p-8 text-center text-sm text-slate-500">Searching posts...</div>
        ) : posts.length === 0 ? (
          <div className="card-surface p-8 text-center text-sm text-slate-500">No matching posts found.</div>
        ) : (
          <div className="space-y-4">
            {posts.map((post) => (
              <PostCard
                key={post.id}
                post={post}
                onPostUpdated={(u) => setPosts((prev) => prev.map((p) => (p.id === u.id ? u : p)))}
                onPostDeleted={(id) => setPosts((prev) => prev.filter((p) => p.id !== id))}
              />
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
