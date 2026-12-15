import axios from 'axios';

const API_BASE = import.meta.env.VITE_API_URL || '/api';

export const api = axios.create({
  baseURL: API_BASE,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('gt_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (res) => res,
  (err) => {
    if (err.response?.status === 401 && !window.location.pathname.startsWith('/login')) {
      localStorage.removeItem('gt_token');
      localStorage.removeItem('gt_user');
    }
    return Promise.reject(err);
  }
);

export function extractErrorMessage(err, fallback = 'Something went wrong. Please try again.') {
  const data = err?.response?.data;
  if (data?.validationErrors) {
    const first = Object.values(data.validationErrors)[0];
    if (first) return first;
  }
  return data?.message || data?.error || err?.message || fallback;
}

export const authApi = {
  register: (data) => api.post('/auth/register', data).then((r) => r.data),
  login: (data) => api.post('/auth/login', data).then((r) => r.data),
  logout: () => api.post('/auth/logout').then((r) => r.data),
  forgotPassword: (data) => api.post('/auth/forgot-password', data).then((r) => r.data),
  resetPassword: (data) => api.post('/auth/reset-password', data).then((r) => r.data),
  changePassword: (data) => api.post('/auth/change-password', data).then((r) => r.data),
  me: () => api.get('/auth/me').then((r) => r.data),
};

export const userApi = {
  getMe: () => api.get('/users/me').then((r) => r.data),
  updateMe: (data) => api.put('/users/me', data).then((r) => r.data),
  uploadAvatar: (file) => {
    const fd = new FormData();
    fd.append('file', file);
    return api.post('/users/me/avatar', fd, { headers: { 'Content-Type': 'multipart/form-data' } }).then((r) => r.data);
  },
  uploadCover: (file) => {
    const fd = new FormData();
    fd.append('file', file);
    return api.post('/users/me/cover', fd, { headers: { 'Content-Type': 'multipart/form-data' } }).then((r) => r.data);
  },
  getByUsername: (username) => api.get(`/users/${username}`).then((r) => r.data),
  follow: (id) => api.post(`/users/${id}/follow`).then((r) => r.data),
  unfollow: (id) => api.delete(`/users/${id}/follow`).then((r) => r.data),
  followers: (id) => api.get(`/users/${id}/followers`).then((r) => r.data),
  following: (id) => api.get(`/users/${id}/following`).then((r) => r.data),
  search: (q, page = 0, size = 12) => api.get('/users/search', { params: { q, page, size } }).then((r) => r.data),
  suggestions: () => api.get('/users/suggestions').then((r) => r.data),
};

export const postApi = {
  feed: (page = 0, size = 10) => api.get('/posts/feed', { params: { page, size } }).then((r) => r.data),
  explore: (params) => api.get('/posts/explore', { params }).then((r) => r.data),
  userPosts: (userId, page = 0, size = 10) => api.get(`/posts/user/${userId}`, { params: { page, size } }).then((r) => r.data),
  create: ({ content, category, tags, imageFile }) => {
    if (imageFile) {
      const fd = new FormData();
      fd.append('content', content);
      if (category) fd.append('category', category);
      if (tags) fd.append('tags', tags);
      fd.append('image', imageFile);
      return api.post('/posts/with-image', fd, { headers: { 'Content-Type': 'multipart/form-data' } }).then((r) => r.data);
    }
    return api.post('/posts', { content, category, tags }).then((r) => r.data);
  },
  update: (id, data) => api.put(`/posts/${id}`, data).then((r) => r.data),
  remove: (id) => api.delete(`/posts/${id}`).then((r) => r.data),
  like: (id) => api.post(`/posts/${id}/like`).then((r) => r.data),
  comments: (id) => api.get(`/posts/${id}/comments`).then((r) => r.data),
  addComment: (id, content) => api.post(`/posts/${id}/comments`, { content }).then((r) => r.data),
  share: (id, commentary) => api.post(`/posts/${id}/share`, { commentary }).then((r) => r.data),
  report: (id, reason, details) => api.post(`/posts/${id}/report`, { reason, details }).then((r) => r.data),
};

export const goalApi = {
  list: () => api.get('/goals').then((r) => r.data),
  create: (data) => api.post('/goals', data).then((r) => r.data),
  update: (id, data) => api.put(`/goals/${id}`, data).then((r) => r.data),
  remove: (id) => api.delete(`/goals/${id}`).then((r) => r.data),
  logProgress: (id, data) => api.post(`/goals/${id}/progress`, data).then((r) => r.data),
  report: () => api.get('/goals/report').then((r) => r.data),
  badges: () => api.get('/goals/badges').then((r) => r.data),
};

export const aiApi = {
  status: () => api.get('/ai/status').then((r) => r.data),
  suggestGoals: (data) => api.post('/ai/goal-suggestions', data).then((r) => r.data),
  recommendSkills: (data) => api.post('/ai/skill-recommendations', data).then((r) => r.data),
  dailyMotivation: (data) => api.post('/ai/daily-motivation', data).then((r) => r.data),
  learningPlan: (data) => api.post('/ai/learning-plan', data).then((r) => r.data),
  goalCoach: (data) => api.post('/ai/goal-coach', data).then((r) => r.data),
  postAssist: (data) => api.post('/ai/post-assist', data).then((r) => r.data),
};

export const messageApi = {
  conversations: () => api.get('/messages/conversations').then((r) => r.data),
  conversation: (partnerId) => api.get(`/messages/conversation/${partnerId}`).then((r) => r.data),
  send: (receiverId, content) => api.post('/messages', { receiverId, content }).then((r) => r.data),
  unreadCount: () => api.get('/messages/unread-count').then((r) => r.data),
};

export const notificationApi = {
  list: (page = 0, size = 20) => api.get('/notifications', { params: { page, size } }).then((r) => r.data),
  unreadCount: () => api.get('/notifications/unread-count').then((r) => r.data),
  markRead: (id) => api.patch(`/notifications/${id}/read`).then((r) => r.data),
  markAllRead: () => api.patch('/notifications/read-all').then((r) => r.data),
  checkReminders: () => api.post('/notifications/check-reminders').then((r) => r.data),
};

export const adminApi = {
  dashboard: () => api.get('/admin/dashboard').then((r) => r.data),
  users: (page = 0, size = 20) => api.get('/admin/users', { params: { page, size } }).then((r) => r.data),
  updateUser: (id, data) => api.patch(`/admin/users/${id}`, data).then((r) => r.data),
  reports: (status = 'ALL', page = 0, size = 20) => api.get('/admin/reports', { params: { status, page, size } }).then((r) => r.data),
  resolveReport: (id, action) => api.post(`/admin/reports/${id}/resolve`, { action }).then((r) => r.data),
  deletePost: (postId) => api.delete(`/admin/posts/${postId}`).then((r) => r.data),
};
