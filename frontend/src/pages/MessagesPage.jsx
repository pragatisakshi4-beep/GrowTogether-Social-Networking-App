import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Send, Search, MessageSquare } from 'lucide-react';
import { extractErrorMessage, messageApi, userApi } from '../api/client';
import { Avatar } from '../components/Avatar';
import { StatusAlert } from '../components/StatusAlert';

export function MessagesPage() {
  const [searchParams] = useSearchParams();
  const initialPartnerId = searchParams.get('partnerId');

  const [conversations, setConversations] = useState([]);
  const [activePartner, setActivePartner] = useState(null);
  const [messages, setMessages] = useState([]);
  const [text, setText] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const [searchResults, setSearchResults] = useState([]);
  const [error, setError] = useState('');
  const [sending, setSending] = useState(false);

  const loadConversations = async () => {
    try {
      const list = await messageApi.conversations();
      setConversations(list);
      if (initialPartnerId && !activePartner) {
        const match = list.find((c) => String(c.partnerId) === String(initialPartnerId));
        if (match) {
          selectPartner(match);
        } else {
          // Partner might not have prior messages yet — look them up
          const users = await userApi.search('', 0, 20);
          const found = (users.content || []).find((u) => String(u.userId) === String(initialPartnerId));
          if (found) {
            selectPartner({
              partnerId: found.userId,
              partnerUsername: found.username,
              partnerFullName: found.fullName,
              partnerHeadline: found.headline,
              partnerAvatarUrl: found.avatarUrl,
            });
          }
        }
      } else if (list.length > 0 && !activePartner) {
        selectPartner(list[0]);
      }
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  useEffect(() => {
    loadConversations();
  }, []);

  const selectPartner = async (partner) => {
    setActivePartner(partner);
    try {
      const history = await messageApi.conversation(partner.partnerId);
      setMessages(history);
      setConversations((prev) =>
        prev.map((c) => (c.partnerId === partner.partnerId ? { ...c, unreadCount: 0 } : c))
      );
    } catch (err) {
      setError(extractErrorMessage(err));
    }
  };

  useEffect(() => {
    if (!activePartner) return;
    const timer = setInterval(async () => {
      try {
        const history = await messageApi.conversation(activePartner.partnerId);
        setMessages(history);
      } catch {
        // Ignore transient poll errors
      }
    }, 6000);
    return () => clearInterval(timer);
  }, [activePartner?.partnerId]);

  const handleUserSearch = async (q) => {
    setSearchQuery(q);
    if (!q.trim()) {
      setSearchResults([]);
      return;
    }
    try {
      const res = await userApi.search(q.trim(), 0, 6);
      setSearchResults(res.content || []);
    } catch {
      // Ignore
    }
  };

  const handleSend = async (e) => {
    e.preventDefault();
    if (!text.trim() || !activePartner) return;
    setSending(true);
    setError('');
    try {
      const sent = await messageApi.send(activePartner.partnerId, text.trim());
      setMessages((prev) => [...prev, sent]);
      setText('');
      await loadConversations();
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setSending(false);
    }
  };

  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-2xl font-extrabold text-slate-900">Messages</h1>
        <p className="text-sm text-slate-500">Connect 1-to-1 with peers and accountability partners.</p>
      </div>

      <StatusAlert type="error" message={error} onClose={() => setError('')} />

      <div className="card-surface overflow-hidden grid lg:grid-cols-12 min-h-[540px]">
        {/* Conversations Sidebar */}
        <div className="lg:col-span-4 border-b lg:border-b-0 lg:border-r border-slate-200 p-4 space-y-4">
          <div className="relative">
            <Search className="h-4 w-4 text-slate-400 absolute left-3 top-3" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => handleUserSearch(e.target.value)}
              placeholder="Find user to message..."
              className="input-field pl-9 py-2 text-xs"
            />
          </div>

          {searchResults.length > 0 && (
            <div className="rounded-xl border border-emerald-200 bg-emerald-50/50 p-2 space-y-1">
              <p className="text-[11px] font-bold text-emerald-800 px-2">Start New Chat</p>
              {searchResults.map((u) => (
                <button
                  key={u.userId}
                  onClick={() => {
                    selectPartner({
                      partnerId: u.userId,
                      partnerUsername: u.username,
                      partnerFullName: u.fullName,
                      partnerHeadline: u.headline,
                      partnerAvatarUrl: u.avatarUrl,
                    });
                    setSearchQuery('');
                    setSearchResults([]);
                  }}
                  className="flex w-full items-center gap-2.5 rounded-lg p-2 text-left hover:bg-white"
                >
                  <Avatar name={u.fullName} src={u.avatarUrl} size="xs" />
                  <div className="min-w-0">
                    <p className="truncate text-xs font-bold text-slate-900">{u.fullName}</p>
                    <p className="truncate text-[11px] text-slate-500">@{u.username}</p>
                  </div>
                </button>
              ))}
            </div>
          )}

          <div className="space-y-1.5">
            {conversations.length === 0 ? (
              <p className="text-xs text-slate-500 p-2">No conversations yet. Search for a user above to say hello!</p>
            ) : (
              conversations.map((c) => (
                <button
                  key={c.partnerId}
                  onClick={() => selectPartner(c)}
                  className={`flex w-full items-center justify-between gap-2.5 rounded-xl p-2.5 text-left transition ${
                    activePartner?.partnerId === c.partnerId ? 'bg-emerald-50 border border-emerald-200' : 'hover:bg-slate-50'
                  }`}
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <Avatar name={c.partnerFullName} src={c.partnerAvatarUrl} size="sm" />
                    <div className="min-w-0">
                      <p className="truncate text-xs font-bold text-slate-900">{c.partnerFullName}</p>
                      <p className="truncate text-[11px] text-slate-500">{c.lastMessage}</p>
                    </div>
                  </div>
                  {c.unreadCount > 0 && (
                    <span className="rounded-full bg-emerald-600 px-2 py-0.5 text-[10px] font-bold text-white">
                      {c.unreadCount}
                    </span>
                  )}
                </button>
              ))
            )}
          </div>
        </div>

        {/* Active Chat Thread */}
        <div className="lg:col-span-8 flex flex-col">
          {!activePartner ? (
            <div className="flex-1 flex flex-col items-center justify-center p-8 text-center text-slate-500 space-y-2">
              <MessageSquare className="h-8 w-8 text-slate-300" />
              <p className="text-sm font-semibold">Select a conversation or search for a member</p>
            </div>
          ) : (
            <>
              <div className="border-b border-slate-200 px-5 py-3.5 flex items-center gap-3 bg-white">
                <Avatar name={activePartner.partnerFullName} src={activePartner.partnerAvatarUrl} size="sm" />
                <div>
                  <p className="text-sm font-bold text-slate-900">{activePartner.partnerFullName}</p>
                  <p className="text-xs text-slate-500">@{activePartner.partnerUsername}</p>
                </div>
              </div>

              <div className="flex-1 p-5 space-y-3 overflow-y-auto max-h-[420px] bg-slate-50/50">
                {messages.length === 0 ? (
                  <p className="text-center text-xs text-slate-400 py-8">Start the conversation with a friendly message!</p>
                ) : (
                  messages.map((m) => (
                    <div key={m.id} className={`flex ${m.mine ? 'justify-end' : 'justify-start'}`}>
                      <div
                        className={`max-w-[75%] rounded-2xl px-4 py-2.5 text-sm shadow-sm ${
                          m.mine
                            ? 'bg-emerald-600 text-white rounded-br-sm'
                            : 'bg-white border border-slate-200 text-slate-800 rounded-bl-sm'
                        }`}
                      >
                        <p className="whitespace-pre-line">{m.content}</p>
                        <p className={`text-[10px] mt-1 ${m.mine ? 'text-emerald-100' : 'text-slate-400'}`}>
                          {new Date(m.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                        </p>
                      </div>
                    </div>
                  ))
                )}
              </div>

              <form onSubmit={handleSend} className="border-t border-slate-200 p-4 flex gap-2 bg-white">
                <input
                  type="text"
                  value={text}
                  onChange={(e) => setText(e.target.value)}
                  placeholder={`Message ${activePartner.partnerFullName}...`}
                  className="input-field"
                />
                <button type="submit" disabled={sending} className="btn-primary shrink-0">
                  <Send className="h-4 w-4" /> Send
                </button>
              </form>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
