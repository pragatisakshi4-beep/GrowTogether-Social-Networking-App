import { Link } from 'react-router-dom';
import {
  Sprout,
  Target,
  Sparkles,
  Users,
  MessageSquare,
  Award,
  ArrowRight,
  CheckCircle2,
  Flame,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export function LandingPage() {
  const { user } = useAuth();

  const features = [
    {
      icon: Users,
      title: 'Growth-First Social Feed',
      desc: 'Share daily learnings, follow mentors, like, comment, and celebrate milestones with peers.',
    },
    {
      icon: Target,
      title: 'Goals, Streaks & Badges',
      desc: 'Set measurable goals with deadlines, log daily progress, maintain streaks, and unlock achievement badges.',
    },
    {
      icon: Sparkles,
      title: 'Grow AI Mentor',
      desc: 'Generate personalized learning plans, goal suggestions, skill roadmaps, and polished community posts.',
    },
    {
      icon: MessageSquare,
      title: '1-to-1 Messaging & Alerts',
      desc: 'Direct message accountability partners and receive instant notifications for replies and reminders.',
    },
  ];

  return (
    <div className="min-h-screen bg-gradient-to-b from-emerald-50/70 via-white to-slate-50">
      {/* Top Navbar */}
      <header className="mx-auto flex max-w-6xl items-center justify-between px-6 py-5">
        <div className="flex items-center gap-2.5">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-600 text-white shadow-sm">
            <Sprout className="h-5 w-5" />
          </div>
          <span className="text-xl font-extrabold tracking-tight text-slate-900">GrowTogether</span>
        </div>
        <div className="flex items-center gap-3">
          {user ? (
            <Link to="/feed" className="btn-primary">
              Open Dashboard <ArrowRight className="h-4 w-4" />
            </Link>
          ) : (
            <>
              <Link to="/login" className="btn-secondary">
                Log in
              </Link>
              <Link to="/register" className="btn-primary">
                Get Started
              </Link>
            </>
          )}
        </div>
      </header>

      {/* Hero Section */}
      <section className="mx-auto max-w-6xl px-6 pt-12 pb-16 lg:grid lg:grid-cols-12 lg:items-center lg:gap-12">
        <div className="lg:col-span-7 space-y-6">
          <div className="inline-flex items-center gap-2 rounded-full bg-emerald-100/80 px-3.5 py-1.5 text-xs font-bold text-emerald-800">
            <Sparkles className="h-3.5 w-3.5" />
            AI-Powered Social Networking & Personal Growth
          </div>
          <h1 className="text-4xl font-extrabold tracking-tight text-slate-900 sm:text-5xl leading-tight">
            Connect, track your goals, and{' '}
            <span className="text-emerald-600">grow together</span> every day.
          </h1>
          <p className="text-lg text-slate-600 max-w-2xl leading-relaxed">
            GrowTogether combines an encouraging learning community, daily streak &amp; goal tracking,
            one-to-one peer messaging, and the Grow AI mentor in one focused platform.
          </p>
          <div className="flex flex-wrap items-center gap-4 pt-2">
            <Link to={user ? '/feed' : '/register'} className="btn-primary px-6 py-3 text-base">
              Start Your Growth Journey <ArrowRight className="h-4 w-4" />
            </Link>
            <Link to="/login" className="btn-secondary px-6 py-3 text-base">
              Explore Demo Accounts
            </Link>
          </div>
          <div className="flex flex-wrap items-center gap-6 pt-4 text-sm text-slate-600">
            <span className="flex items-center gap-1.5">
              <CheckCircle2 className="h-4 w-4 text-emerald-600" /> Spring Boot + MySQL
            </span>
            <span className="flex items-center gap-1.5">
              <CheckCircle2 className="h-4 w-4 text-emerald-600" /> JWT Secured
            </span>
            <span className="flex items-center gap-1.5">
              <CheckCircle2 className="h-4 w-4 text-emerald-600" /> Grow AI Assistant
            </span>
          </div>
        </div>

        {/* Hero Preview Card */}
        <div className="mt-10 lg:mt-0 lg:col-span-5">
          <div className="card-surface p-6 space-y-5 shadow-lg border-emerald-100">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2.5">
                <div className="h-10 w-10 rounded-full bg-emerald-600 text-white font-bold flex items-center justify-center">
                  PS
                </div>
                <div>
                  <p className="text-sm font-bold text-slate-900">Priya Sharma</p>
                  <p className="text-xs text-slate-500">Full-Stack Developer</p>
                </div>
              </div>
              <span className="inline-flex items-center gap-1 rounded-full bg-amber-50 px-3 py-1 text-xs font-bold text-amber-700 border border-amber-200">
                <Flame className="h-3.5 w-3.5 text-amber-500" /> 9-Day Streak
              </span>
            </div>

            <div className="rounded-xl bg-slate-50 p-4 border border-slate-200 space-y-2">
              <div className="flex items-center justify-between text-xs font-semibold">
                <span className="text-slate-700">Spring Boot &amp; React Architecture</span>
                <span className="text-emerald-700">70%</span>
              </div>
              <div className="h-2.5 w-full rounded-full bg-slate-200 overflow-hidden">
                <div className="h-full w-[70%] rounded-full bg-emerald-600" />
              </div>
              <p className="text-xs text-slate-500">7 / 10 modules completed · +310 pts</p>
            </div>

            <div className="rounded-xl bg-emerald-50/80 p-4 border border-emerald-100 space-y-1.5">
              <p className="text-xs font-bold text-emerald-800 flex items-center gap-1.5">
                <Sparkles className="h-3.5 w-3.5" /> Grow AI Tip
              </p>
              <p className="text-xs text-emerald-900 leading-relaxed">
                &ldquo;Break your remaining 3 modules into 25-minute daily sessions to lock in your 10-day milestone badge.&rdquo;
              </p>
            </div>

            <div className="flex items-center justify-between text-xs text-slate-500 pt-1">
              <span className="flex items-center gap-1 font-semibold text-slate-700">
                <Award className="h-4 w-4 text-emerald-600" /> 4 Badges Unlocked
              </span>
              <span>Community Active</span>
            </div>
          </div>
        </div>
      </section>

      {/* Feature Grid */}
      <section className="mx-auto max-w-6xl px-6 py-12">
        <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {features.map((f) => {
            const Icon = f.icon;
            return (
              <div key={f.title} className="card-surface p-5 space-y-3 hover:border-emerald-200 transition">
                <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-50 text-emerald-600">
                  <Icon className="h-5 w-5" />
                </div>
                <h3 className="font-bold text-slate-900">{f.title}</h3>
                <p className="text-sm text-slate-600 leading-relaxed">{f.desc}</p>
              </div>
            );
          })}
        </div>
      </section>
    </div>
  );
}
