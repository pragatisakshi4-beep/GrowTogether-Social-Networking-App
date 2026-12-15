import { useState } from 'react';
import { Link } from 'react-router-dom';
import { Heart, MessageCircle, Share2, Flag, Trash2, Edit3, Send, Check, X } from 'lucide-react';
import { postApi, extractErrorMessage } from '../api/client';
import { Avatar } from './Avatar';

export function PostCard({ post, onPostUpdated, onPostDeleted, onShared }) {
  const [showComments, setShowComments] = useState(false);
  const [comments, setComments] = useState([]);
  const [loadingComments, setLoadingComments] = useState(false);
  const [commentText, setCommentText] = useState('');
  const [editing, setEditing] = useState(false);
  const [editContent, setEditContent] = useState(post.content);
  const [sharing, setSharing] = useState(false);
  const [shareNote, setShareNote] = useState('');
  const [reporting, setReporting] = useState(false);
  const [reportReason, setReportReason] = useState('Spam or misleading');
  const [reportDetails, setReportDetails] = useState('');
  const [feedback, setFeedback] = useState(null);

  const handleLike = async () => {
    try {
      const updated = await postApi.like(post.id);
      onPostUpdated?.(updated);
    } catch (err) {
      setFeedback({ type: 'error', text: extractErrorMessage(err) });
    }
  };

  const toggleComments = async () => {
    const next = !showComments;
    setShowComments(next);
    if (next && comments.length === 0) {
      setLoadingComments(true);
      try {
        const list = await postApi.comments(post.id);
        setComments(list);
      } catch (err) {
        setFeedback({ type: 'error', text: extractErrorMessage(err) });
      } finally {
        setLoadingComments(false);
      }
    }
  };

  const handleAddComment = async (e) => {
    e.preventDefault();
    if (!commentText.trim()) return;
    try {
      const created = await postApi.addComment(post.id, commentText.trim());
      setComments((prev) => [...prev, created]);
      setCommentText('');
      onPostUpdated?.({ ...post, commentsCount: (post.commentsCount || 0) + 1 });
    } catch (err) {
      setFeedback({ type: 'error', text: extractErrorMessage(err) });
    }
  };

  const handleSaveEdit = async () => {
    if (!editContent.trim()) return;
    try {
      const updated = await postApi.update(post.id, {
        content: editContent.trim(),
        category: post.category,
        tags: (post.tags || []).join(', '),
      });
      setEditing(false);
      onPostUpdated?.(updated);
    } catch (err) {
      setFeedback({ type: 'error', text: extractErrorMessage(err) });
    }
  };

  const handleDelete = async () => {
    try {
      await postApi.remove(post.id);
      onPostDeleted?.(post.id);
    } catch (err) {
      setFeedback({ type: 'error', text: extractErrorMessage(err) });
    }
  };

  const handleShare = async (e) => {
    e.preventDefault();
    try {
      const sharedPost = await postApi.share(post.id, shareNote.trim());
      setSharing(false);
      setShareNote('');
      onPostUpdated?.({ ...post, sharesCount: (post.sharesCount || 0) + 1 });
      onShared?.(sharedPost);
      setFeedback({ type: 'success', text: 'Post shared to your feed!' });
    } catch (err) {
      setFeedback({ type: 'error', text: extractErrorMessage(err) });
    }
  };

  const handleReport = async (e) => {
    e.preventDefault();
    try {
      await postApi.report(post.id, reportReason, reportDetails);
      setReporting(false);
      setReportDetails('');
      setFeedback({ type: 'success', text: 'Post reported for moderation review.' });
    } catch (err) {
      setFeedback({ type: 'error', text: extractErrorMessage(err) });
    }
  };

  return (
    <article className="card-surface p-5 space-y-4">
      {/* Header */}
      <div className="flex items-start justify-between gap-3">
        <div className="flex items-center gap-3">
          <Link to={`/profile/${post.authorUsername}`}>
            <Avatar name={post.authorFullName} src={post.authorAvatarUrl} size="md" />
          </Link>
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <Link
                to={`/profile/${post.authorUsername}`}
                className="font-bold text-slate-900 hover:text-emerald-700 transition"
              >
                {post.authorFullName}
              </Link>
              <span className="text-xs text-slate-500">@{post.authorUsername}</span>
              {post.category && (
                <span className="rounded-full bg-emerald-50 px-2.5 py-0.5 text-[11px] font-semibold text-emerald-700">
                  {post.category}
                </span>
              )}
            </div>
            <p className="text-xs text-slate-500">
              {post.authorHeadline || 'GrowTogether Member'} · {new Date(post.createdAt).toLocaleString()}
            </p>
          </div>
        </div>

        <div className="flex items-center gap-1">
          {post.ownPost ? (
            <>
              <button
                onClick={() => setEditing(!editing)}
                className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
                title="Edit post"
              >
                <Edit3 className="h-4 w-4" />
              </button>
              <button
                onClick={handleDelete}
                className="rounded-lg p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600"
                title="Delete post"
              >
                <Trash2 className="h-4 w-4" />
              </button>
            </>
          ) : (
            <button
              onClick={() => setReporting(!reporting)}
              className="rounded-lg p-1.5 text-slate-400 hover:bg-amber-50 hover:text-amber-600"
              title="Report post"
            >
              <Flag className="h-4 w-4" />
            </button>
          )}
        </div>
      </div>

      {/* Content */}
      {editing ? (
        <div className="space-y-2">
          <textarea
            value={editContent}
            onChange={(e) => setEditContent(e.target.value)}
            rows={3}
            className="input-field"
          />
          <div className="flex gap-2 justify-end">
            <button onClick={() => setEditing(false)} className="btn-secondary py-1.5 px-3 text-xs">
              <X className="h-3.5 w-3.5" /> Cancel
            </button>
            <button onClick={handleSaveEdit} className="btn-primary py-1.5 px-3 text-xs">
              <Check className="h-3.5 w-3.5" /> Save
            </button>
          </div>
        </div>
      ) : (
        <p className="whitespace-pre-line text-[15px] leading-relaxed text-slate-800">{post.content}</p>
      )}

      {/* Optional uploaded image */}
      {post.imageUrl && (
        <img
          src={post.imageUrl}
          alt="Post attachment"
          className="max-h-96 w-full rounded-xl object-cover border border-slate-200"
        />
      )}

      {/* Shared post preview */}
      {post.sharedPost && (
        <div className="rounded-xl border border-slate-200 bg-slate-50 p-4 space-y-2">
          <div className="flex items-center gap-2">
            <Avatar name={post.sharedPost.authorFullName} src={post.sharedPost.authorAvatarUrl} size="xs" />
            <Link
              to={`/profile/${post.sharedPost.authorUsername}`}
              className="text-xs font-bold text-slate-900 hover:text-emerald-700"
            >
              {post.sharedPost.authorFullName}
            </Link>
            <span className="text-xs text-slate-500">@{post.sharedPost.authorUsername}</span>
          </div>
          <p className="text-sm text-slate-700 whitespace-pre-line">{post.sharedPost.content}</p>
          {post.sharedPost.imageUrl && (
            <img src={post.sharedPost.imageUrl} alt="Shared attachment" className="max-h-60 w-full rounded-lg object-cover" />
          )}
        </div>
      )}

      {/* Tags */}
      {post.tags && post.tags.length > 0 && (
        <div className="flex flex-wrap gap-1.5">
          {post.tags.map((tag) => (
            <span key={tag} className="rounded-lg bg-slate-100 px-2.5 py-0.5 text-xs font-medium text-slate-600">
              #{tag.replace(/^#/, '')}
            </span>
          ))}
        </div>
      )}

      {feedback && (
        <p className={`text-xs font-medium ${feedback.type === 'error' ? 'text-rose-600' : 'text-emerald-700'}`}>
          {feedback.text}
        </p>
      )}

      {/* Actions */}
      <div className="flex items-center gap-2 border-t border-slate-100 pt-3">
        <button
          onClick={handleLike}
          className={`flex items-center gap-1.5 rounded-xl px-3 py-1.5 text-xs font-semibold transition ${
            post.likedByCurrentUser
              ? 'bg-rose-50 text-rose-600'
              : 'text-slate-600 hover:bg-slate-100'
          }`}
        >
          <Heart className={`h-4 w-4 ${post.likedByCurrentUser ? 'fill-rose-600' : ''}`} />
          {post.likesCount} {post.likesCount === 1 ? 'Like' : 'Likes'}
        </button>

        <button
          onClick={toggleComments}
          className="flex items-center gap-1.5 rounded-xl px-3 py-1.5 text-xs font-semibold text-slate-600 hover:bg-slate-100 transition"
        >
          <MessageCircle className="h-4 w-4" />
          {post.commentsCount} Comments
        </button>

        <button
          onClick={() => setSharing(!sharing)}
          className="flex items-center gap-1.5 rounded-xl px-3 py-1.5 text-xs font-semibold text-slate-600 hover:bg-slate-100 transition"
        >
          <Share2 className="h-4 w-4" />
          {post.sharesCount} Shares
        </button>
      </div>

      {/* Share box */}
      {sharing && (
        <form onSubmit={handleShare} className="rounded-xl bg-slate-50 p-3 space-y-2 border border-slate-200">
          <input
            type="text"
            value={shareNote}
            onChange={(e) => setShareNote(e.target.value)}
            placeholder="Add your thoughts before sharing (optional)..."
            className="input-field bg-white"
          />
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setSharing(false)} className="btn-secondary py-1.5 px-3 text-xs">
              Cancel
            </button>
            <button type="submit" className="btn-primary py-1.5 px-3 text-xs">
              Share Post
            </button>
          </div>
        </form>
      )}

      {/* Report box */}
      {reporting && (
        <form onSubmit={handleReport} className="rounded-xl bg-amber-50/70 p-3 space-y-2 border border-amber-200">
          <p className="text-xs font-bold text-amber-900">Report Post to Moderation Team</p>
          <select
            value={reportReason}
            onChange={(e) => setReportReason(e.target.value)}
            className="input-field bg-white"
          >
            <option>Spam or misleading</option>
            <option>Harassment or disrespectful behavior</option>
            <option>Inappropriate content</option>
            <option>Off-topic or promotional</option>
          </select>
          <input
            type="text"
            value={reportDetails}
            onChange={(e) => setReportDetails(e.target.value)}
            placeholder="Additional details (optional)..."
            className="input-field bg-white"
          />
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setReporting(false)} className="btn-secondary py-1.5 px-3 text-xs">
              Cancel
            </button>
            <button type="submit" className="rounded-xl bg-amber-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-amber-700">
              Submit Report
            </button>
          </div>
        </form>
      )}

      {/* Comments Section */}
      {showComments && (
        <div className="space-y-3 border-t border-slate-100 pt-3">
          {loadingComments ? (
            <p className="text-xs text-slate-500">Loading comments...</p>
          ) : (
            <div className="space-y-2.5 max-h-60 overflow-y-auto pr-1">
              {comments.length === 0 && (
                <p className="text-xs text-slate-500">No comments yet. Be the first to encourage!</p>
              )}
              {comments.map((c) => (
                <div key={c.id} className="flex items-start gap-2.5 rounded-xl bg-slate-50 p-2.5">
                  <Avatar name={c.authorFullName} src={c.authorAvatarUrl} size="xs" />
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-2">
                      <span className="text-xs font-bold text-slate-900">{c.authorFullName}</span>
                      <span className="text-[11px] text-slate-400">
                        {new Date(c.createdAt).toLocaleString()}
                      </span>
                    </div>
                    <p className="text-xs text-slate-700 mt-0.5">{c.content}</p>
                  </div>
                </div>
              ))}
            </div>
          )}

          <form onSubmit={handleAddComment} className="flex gap-2">
            <input
              type="text"
              value={commentText}
              onChange={(e) => setCommentText(e.target.value)}
              placeholder="Write an encouraging comment..."
              className="input-field py-2 text-xs"
            />
            <button type="submit" className="btn-primary py-2 px-3 text-xs shrink-0">
              <Send className="h-3.5 w-3.5" />
            </button>
          </form>
        </div>
      )}
    </article>
  );
}
