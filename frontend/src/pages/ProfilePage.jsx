import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  Camera,
  MapPin,
  Globe,
  Award,
  Flame,
  UserPlus,
  UserMinus,
  Edit3,
  MessageSquare,
  X,
} from 'lucide-react';
import { extractErrorMessage, goalApi, postApi, userApi } from '../api/client';
import { Avatar } from '../components/Avatar';
import { PostCard } from '../components/PostCard';
import { StatusAlert } from '../components/StatusAlert';
import { useAuth } from '../context/AuthContext';

export function ProfilePage() {
  const { username } = useParams();
  const { refreshUser } = useAuth();
  const [profile, setProfile] = useState(null);
  const [posts, setPosts] = useState([]);
  const [badges, setBadges] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  // Edit mode
  const [editing, setEditing] = useState(false);
  const [form, setForm] = useState({
    fullName: '',
    headline: '',
    bio: '',
    location: '',
    website: '',
    skills: '',
    interests: '',
  });

  // Followers / Following modal
  const [listModal, setListModal] = useState(null); // { title, users }

  const loadProfile = async () => {
    setLoading(true);
    setError('');
    try {
      const p = username ? await userApi.getByUsername(username) : await userApi.getMe();
      setProfile(p);
      setForm({
        fullName: p.fullName || '',
        headline: p.headline || '',
        bio: p.bio || '',
        location: p.location || '',
        website: p.website || '',
        skills: (p.skills || []).join(', '),
        interests: (p.interests || []).join(', '),
      });

      const [postsPage, badgeList] = await Promise.all([
        postApi.userPosts(p.userId, 0, 20),
        p.ownProfile ? goalApi.badges() : Promise.resolve([]),
      ]);
      setPosts(postsPage.content || []);
      setBadges((badgeList || []).filter((b) => b.earned));
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadProfile();
  }, [username]);

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      const updated = await userApi.updateMe({
        fullName: form.fullName,
        headline: form.headline,
        bio: form.bio,
        location: form.location,
        website: form.website,
        skills: form.skills.split(',').map((s) => s.trim()).filter(Boolean),
        interests: form.interests.split(',').map((s) => s.trim()).filter(Boolean),
      });
      setProfile(updated);
      setEditing(false);
      setSuccess('Profile updated successfully!');
      await refreshUser();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleAvatarUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    try {
      const updated = await userApi.uploadAvatar(file);
      setProfile(updated);
      setSuccess('Profile picture updated!');
      await refreshUser();
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const handleToggleFollow = async () => {
    try {
      const updated = profile.followingByCurrentUser
        ? await userApi.unfollow(profile.userId)
        : await userApi.follow(profile.userId);
      setProfile(updated);
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  const openConnections = async (kind) => {
    try {
      const users = kind === 'followers'
        ? await userApi.followers(profile.userId)
        : await userApi.following(profile.userId);
      setListModal({ title: kind === 'followers' ? 'Followers' : 'Following', users });
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  if (loading) {
    return <div className="card-surface p-8 text-center text-sm text-slate-500">Loading profile...</div>;
  }

  if (!profile) {
    return <StatusAlert type="error" message={error || 'Profile not found.'} />;
  }

  return (
    <div className="space-y-6">
      <StatusAlert type="error" message={error} onClose={() => setError('')} />
      <StatusAlert type="success" message={success} onClose={() => setSuccess('')} />

      {/* Profile Header Card */}
      <div className="card-surface overflow-hidden">
        <div className="h-32 bg-gradient-to-r from-emerald-600 via-teal-600 to-sky-600" />
        <div className="px-6 pb-6">
          <div className="-mt-12 flex flex-wrap items-end justify-between gap-4">
            <div className="relative">
              <Avatar name={profile.fullName} src={profile.avatarUrl} size="xl" />
              {profile.ownProfile && (
                <label
                  title="Upload profile picture"
                  className="absolute bottom-0 right-0 flex h-8 w-8 cursor-pointer items-center justify-center rounded-full bg-white border border-slate-200 shadow-sm hover:bg-slate-50"
                >
                  <Camera className="h-4 w-4 text-slate-700" />
                  <input type="file" accept="image/*" onChange={handleAvatarUpload} className="hidden" />
                </label>
              )}
            </div>

            <div className="flex flex-wrap gap-2">
              {profile.ownProfile ? (
                <button onClick={() => setEditing(!editing)} className="btn-secondary text-xs">
                  <Edit3 className="h-4 w-4" />
                  {editing ? 'Close Editor' : 'Edit Profile'}
                </button>
              ) : (
                <>
                  <button onClick={handleToggleFollow} className={profile.followingByCurrentUser ? 'btn-secondary text-xs' : 'btn-primary text-xs'}>
                    {profile.followingByCurrentUser ? (
                      <>
                        <UserMinus className="h-4 w-4" /> Unfollow
                      </>
                    ) : (
                      <>
                        <UserPlus className="h-4 w-4" /> Follow
                      </>
                    )}
                  </button>
                  <Link to={`/messages?partnerId=${profile.userId}`} className="btn-secondary text-xs">
                    <MessageSquare className="h-4 w-4" /> Message
                  </Link>
                </>
              )}
            </div>
          </div>

          <div className="mt-4 space-y-2">
            <div className="flex flex-wrap items-center gap-2">
              <h1 className="text-2xl font-extrabold text-slate-900">{profile.fullName}</h1>
              <span className="text-sm text-slate-500">@{profile.username}</span>
              <span className="inline-flex items-center gap-1 rounded-full bg-amber-50 px-2.5 py-0.5 text-xs font-bold text-amber-700 border border-amber-200">
                <Flame className="h-3.5 w-3.5 text-amber-500" /> {profile.currentStreak}d streak
              </span>
              <span className="rounded-full bg-emerald-50 px-2.5 py-0.5 text-xs font-bold text-emerald-700">
                {profile.points} pts
              </span>
            </div>
            {profile.headline && <p className="text-sm font-medium text-slate-700">{profile.headline}</p>}
            {profile.bio && <p className="text-sm text-slate-600 max-w-3xl">{profile.bio}</p>}

            <div className="flex flex-wrap items-center gap-4 pt-1 text-xs text-slate-500">
              {profile.location && (
                <span className="flex items-center gap-1">
                  <MapPin className="h-3.5 w-3.5" /> {profile.location}
                </span>
              )}
              {profile.website && (
                <a href={profile.website} target="_blank" rel="noreferrer" className="flex items-center gap-1 text-emerald-700 hover:underline">
                  <Globe className="h-3.5 w-3.5" /> {profile.website}
                </a>
              )}
            </div>

            {/* Stats Bar */}
            <div className="flex flex-wrap gap-6 pt-3 text-sm">
              <button onClick={() => openConnections('followers')} className="hover:text-emerald-700">
                <span className="font-extrabold text-slate-900">{profile.followersCount}</span>{' '}
                <span className="text-slate-500">Followers</span>
              </button>
              <button onClick={() => openConnections('following')} className="hover:text-emerald-700">
                <span className="font-extrabold text-slate-900">{profile.followingCount}</span>{' '}
                <span className="text-slate-500">Following</span>
              </button>
              <span>
                <span className="font-extrabold text-slate-900">{profile.postsCount}</span>{' '}
                <span className="text-slate-500">Posts</span>
              </span>
              <span>
                <span className="font-extrabold text-slate-900">{profile.completedGoalsCount}</span>{' '}
                <span className="text-slate-500">Goals Completed</span>
              </span>
            </div>
          </div>
        </div>
      </div>

      {/* Edit Form */}
      {editing && (
        <form onSubmit={handleSaveProfile} className="card-surface p-6 space-y-4">
          <h2 className="text-lg font-bold text-slate-900">Edit Profile Information</h2>
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Full Name</label>
              <input value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} className="input-field" required />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Headline</label>
              <input value={form.headline} onChange={(e) => setForm({ ...form, headline: e.target.value })} className="input-field" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Location</label>
              <input value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })} className="input-field" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Website</label>
              <input value={form.website} onChange={(e) => setForm({ ...form, website: e.target.value })} placeholder="https://..." className="input-field" />
            </div>
          </div>
          <div>
            <label className="block text-xs font-semibold text-slate-700 mb-1">Bio</label>
            <textarea rows={3} value={form.bio} onChange={(e) => setForm({ ...form, bio: e.target.value })} className="input-field" />
          </div>
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Skills (comma-separated)</label>
              <input value={form.skills} onChange={(e) => setForm({ ...form, skills: e.target.value })} placeholder="Java, Spring Boot, React" className="input-field" />
            </div>
            <div>
              <label className="block text-xs font-semibold text-slate-700 mb-1">Interests (comma-separated)</label>
              <input value={form.interests} onChange={(e) => setForm({ ...form, interests: e.target.value })} placeholder="AI, Clean Architecture" className="input-field" />
            </div>
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setEditing(false)} className="btn-secondary">Cancel</button>
            <button type="submit" className="btn-primary">Save Changes</button>
          </div>
        </form>
      )}

      {/* Skills, Interests & Badges + Posts */}
      <div className="grid gap-6 lg:grid-cols-12">
        <div className="lg:col-span-4 space-y-5">
          <div className="card-surface p-5 space-y-4">
            <div>
              <h3 className="text-sm font-bold text-slate-900 mb-2">Skills</h3>
              <div className="flex flex-wrap gap-1.5">
                {(profile.skills || []).length === 0 && <span className="text-xs text-slate-400">No skills added yet.</span>}
                {(profile.skills || []).map((s) => (
                  <span key={s} className="rounded-lg bg-emerald-50 px-2.5 py-1 text-xs font-semibold text-emerald-700">{s}</span>
                ))}
              </div>
            </div>
            <div>
              <h3 className="text-sm font-bold text-slate-900 mb-2">Interests</h3>
              <div className="flex flex-wrap gap-1.5">
                {(profile.interests || []).length === 0 && <span className="text-xs text-slate-400">No interests added yet.</span>}
                {(profile.interests || []).map((i) => (
                  <span key={i} className="rounded-lg bg-slate-100 px-2.5 py-1 text-xs font-semibold text-slate-700">{i}</span>
                ))}
              </div>
            </div>
          </div>

          {badges.length > 0 && (
            <div className="card-surface p-5 space-y-3">
              <h3 className="text-sm font-bold text-slate-900 flex items-center gap-2">
                <Award className="h-4 w-4 text-amber-500" /> Earned Achievements
              </h3>
              <div className="space-y-2">
                {badges.map((b) => (
                  <div key={b.id} className="rounded-xl bg-amber-50/70 p-3 border border-amber-100">
                    <p className="text-xs font-bold text-amber-900">{b.name}</p>
                    <p className="text-[11px] text-amber-800">{b.description}</p>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>

        <div className="lg:col-span-8 space-y-4">
          <h2 className="text-lg font-bold text-slate-900">Posts by {profile.fullName}</h2>
          {posts.length === 0 ? (
            <div className="card-surface p-8 text-center text-sm text-slate-500">No posts published yet.</div>
          ) : (
            posts.map((post) => (
              <PostCard
                key={post.id}
                post={post}
                onPostUpdated={(u) => setPosts((prev) => prev.map((p) => (p.id === u.id ? u : p)))}
                onPostDeleted={(id) => setPosts((prev) => prev.filter((p) => p.id !== id))}
              />
            ))
          )}
        </div>
      </div>

      {/* Followers / Following Modal */}
      {listModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <div className="w-full max-w-md card-surface p-6 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold text-slate-900">{listModal.title}</h3>
              <button onClick={() => setListModal(null)} className="rounded-lg p-1 text-slate-400 hover:bg-slate-100">
                <X className="h-5 w-5" />
              </button>
            </div>
            <div className="space-y-3 max-h-80 overflow-y-auto">
              {listModal.users.length === 0 ? (
                <p className="text-sm text-slate-500">No users to show.</p>
              ) : (
                listModal.users.map((u) => (
                  <Link
                    key={u.userId}
                    to={`/profile/${u.username}`}
                    onClick={() => setListModal(null)}
                    className="flex items-center gap-3 rounded-xl p-2 hover:bg-slate-50"
                  >
                    <Avatar name={u.fullName} src={u.avatarUrl} size="sm" />
                    <div className="min-w-0">
                      <p className="text-sm font-bold text-slate-900 truncate">{u.fullName}</p>
                      <p className="text-xs text-slate-500 truncate">@{u.username}</p>
                    </div>
                  </Link>
                ))
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
