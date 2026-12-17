import React, { useEffect, useState } from 'react';
import {
  ArrowLeft,
  Bell,
  Calendar,
  Check,
  CheckCheck,
  ChevronLeft,
  ChevronRight,
  Clock,
  Heart,
  MapPin,
  Mic,
  Pause,
  Play,
  Send,
  ShieldAlert,
  Star,
  Users,
  X,
} from 'lucide-react';
import {
  ActivityItem,
  ChatThread,
  ModerationReport,
  NotificationItem,
  StoryItem,
} from '../data/alonPreviewData';

/* 1. Story 24h Viewer Modal */
interface StoryViewerModalProps {
  stories: StoryItem[];
  initialIndex: number;
  onClose: () => void;
  onReact: (storyId: string, emoji: string) => void;
}

export const StoryViewerModal: React.FC<StoryViewerModalProps> = ({
  stories,
  initialIndex,
  onClose,
  onReact,
}) => {
  const [index, setIndex] = useState(initialIndex);
  const [lastEmoji, setLastEmoji] = useState<string | null>(null);
  const current = stories[index];

  if (!current) return null;

  const emojis = ['🔥', '😍', '👏', '🌴', '🌋'];

  return (
    <div className="absolute inset-0 z-50 flex flex-col bg-black text-white">
      {/* Progress segments */}
      <div className="flex gap-1 px-3 pt-3">
        {stories.map((st, idx) => (
          <div key={st.id} className="h-1 flex-1 overflow-hidden rounded-full bg-white/25">
            <div
              className="h-full rounded-full bg-white transition-all duration-300"
              style={{
                width: idx < index ? '100%' : idx === index ? '75%' : '0%',
              }}
            />
          </div>
        ))}
      </div>

      {/* Header */}
      <div className="flex items-center justify-between px-3 py-3">
        <div className="flex items-center gap-2.5">
          <div
            className="flex h-9 w-9 items-center justify-center rounded-full text-xs font-extrabold text-white"
            style={{ backgroundColor: current.avatarTone }}
          >
            {current.authorInitials}
          </div>
          <div>
            <div className="flex items-center gap-1.5">
              <span className="text-xs font-bold">{current.authorName}</span>
              <span className="rounded-full bg-white/15 px-2 py-0.5 text-[10px]">
                Expire dans {current.expiresInHours}h
              </span>
            </div>
            <p className="text-[11px] text-white/75">{current.commune}</p>
          </div>
        </div>
        <button
          type="button"
          onClick={onClose}
          className="flex h-9 w-9 items-center justify-center rounded-full bg-white/15 hover:bg-white/25 cursor-pointer"
          aria-label="Fermer la story"
        >
          <X className="h-4 w-4" />
        </button>
      </div>

      {/* Media & Nav Arrows */}
      <div className="relative flex-1 overflow-hidden">
        <img
          src={current.image}
          alt={current.caption}
          className="h-full w-full object-cover"
        />
        <div className="absolute inset-x-0 bottom-0 bg-gradient-to-t from-black/85 via-black/35 to-transparent p-4">
          <p className="text-xs leading-relaxed text-white">{current.caption}</p>
        </div>

        <button
          type="button"
          onClick={() => setIndex((i) => Math.max(0, i - 1))}
          disabled={index === 0}
          className="absolute left-2 top-1/2 flex h-9 w-9 -translate-y-1/2 items-center justify-center rounded-full bg-black/40 text-white disabled:opacity-25 cursor-pointer"
          aria-label="Story précédente"
        >
          <ChevronLeft className="h-5 w-5" />
        </button>
        <button
          type="button"
          onClick={() => (index < stories.length - 1 ? setIndex(index + 1) : onClose())}
          className="absolute right-2 top-1/2 flex h-9 w-9 -translate-y-1/2 items-center justify-center rounded-full bg-black/40 text-white cursor-pointer"
          aria-label="Story suivante"
        >
          <ChevronRight className="h-5 w-5" />
        </button>
      </div>

      {/* Emoji Reactions Bar */}
      <div className="flex items-center justify-between gap-2 bg-black/95 px-3 py-3">
        <span className="text-[11px] font-medium text-white/75">
          {lastEmoji ? `Réaction ${lastEmoji} envoyée !` : 'Réagir :'}
        </span>
        <div className="flex items-center gap-1.5">
          {emojis.map((emoji) => (
            <button
              key={emoji}
              type="button"
              onClick={() => {
                onReact(current.id, emoji);
                setLastEmoji(emoji);
              }}
              className="flex items-center gap-1 rounded-full bg-white/10 px-2.5 py-1.5 text-xs hover:bg-white/25 cursor-pointer"
            >
              <span>{emoji}</span>
              <span className="text-[10px] font-bold text-white/80">
                {current.reactions[emoji] ?? 0}
              </span>
            </button>
          ))}
        </div>
      </div>
    </div>
  );
};

/* 2. Activity Detail Screen */
interface ActivityDetailModalProps {
  activity: ActivityItem;
  dark: boolean;
  onClose: () => void;
  onToggleFavorite: (id: string) => void;
  onJoinAction: (id: string) => void;
  onAddReview: (id: string, rating: number, comment: string) => void;
}

export const ActivityDetailModal: React.FC<ActivityDetailModalProps> = ({
  activity,
  dark,
  onClose,
  onToggleFavorite,
  onJoinAction,
  onAddReview,
}) => {
  const [reviewRating, setReviewRating] = useState(5);
  const [reviewText, setReviewText] = useState('');

  const bg = dark ? '#101415' : '#FBF8F3';
  const surface = dark ? '#181E20' : '#FFFFFF';
  const borderColor = dark ? '#2B3538' : '#E5DFD5';
  const textPrimary = dark ? '#EBE6DF' : '#1C1B18';
  const textMuted = dark ? '#A4ABA8' : '#6A655D';
  const primary = dark ? '#FFB5A3' : '#D94E2E';

  const fillPct = Math.min(
    100,
    Math.round((activity.participantsCount / activity.maxParticipants) * 100)
  );

  const handleSubmitReview = (e: React.FormEvent) => {
    e.preventDefault();
    if (!reviewText.trim()) return;
    onAddReview(activity.id, reviewRating, reviewText.trim());
    setReviewText('');
  };

  return (
    <div
      className="alon-scroll absolute inset-0 z-40 flex flex-col overflow-y-auto"
      style={{ backgroundColor: bg, color: textPrimary }}
    >
      {/* Hero header */}
      <div className="relative h-52 shrink-0">
        <img
          src={activity.image}
          alt={activity.title}
          className="h-full w-full object-cover"
        />
        <div className="absolute inset-0 bg-gradient-to-t from-black/70 via-transparent to-black/35" />
        <div className="absolute top-3 left-3 right-3 flex items-center justify-between">
          <button
            type="button"
            onClick={onClose}
            className="flex h-10 w-10 items-center justify-center rounded-full bg-black/50 text-white backdrop-blur-sm cursor-pointer"
            aria-label="Retour"
          >
            <ArrowLeft className="h-5 w-5" />
          </button>
          <button
            type="button"
            onClick={() => onToggleFavorite(activity.id)}
            className="flex h-10 w-10 items-center justify-center rounded-full bg-black/50 text-white backdrop-blur-sm cursor-pointer"
            aria-label="Ajouter aux favoris"
          >
            <Heart
              className="h-5 w-5"
              fill={activity.isFavorite ? '#D94E2E' : 'none'}
              color={activity.isFavorite ? '#D94E2E' : '#FFFFFF'}
            />
          </button>
        </div>
        <div className="absolute bottom-3 left-3 right-3 text-white">
          <span className="rounded-lg bg-[#D94E2E] px-2 py-0.5 text-[10px] font-bold uppercase tracking-wide">
            {activity.category} • {activity.commune}
          </span>
          <h3 className="mt-1 text-base font-extrabold leading-snug">{activity.title}</h3>
        </div>
      </div>

      <div className="space-y-3 p-3.5 pb-6">
        {/* Organizer Card */}
        <div
          className="flex items-center justify-between rounded-2xl border p-3"
          style={{ backgroundColor: surface, borderColor }}
        >
          <div>
            <p className="text-xs font-bold">{activity.organizerName}</p>
            <p className="text-[11px]" style={{ color: textMuted }}>
              Organisateur • {activity.organizerHandle}
            </p>
          </div>
          <div className="flex items-center gap-1 rounded-xl bg-[#2E6F40]/15 px-2.5 py-1 text-xs font-bold text-[#2E6F40]">
            <Star className="h-3.5 w-3.5 fill-current" />
            <span>{activity.organizerRating.toFixed(1)}</span>
          </div>
        </div>

        {/* Key Logistics */}
        <div
          className="space-y-2 rounded-2xl border p-3 text-xs"
          style={{ backgroundColor: surface, borderColor }}
        >
          <div className="flex items-center gap-2">
            <Calendar className="h-4 w-4 shrink-0" style={{ color: primary }} />
            <span className="font-semibold">
              {activity.dateLabel} à {activity.timeLabel}
            </span>
          </div>
          <div className="flex items-center gap-2">
            <MapPin className="h-4 w-4 shrink-0 text-[#0E7C7B]" />
            <span>
              {activity.meetingPoint} ({activity.commune})
            </span>
          </div>
          <div className="pt-1">
            <div className="mb-1 flex items-center justify-between text-[11px]">
              <span className="flex items-center gap-1 font-semibold">
                <Users className="h-3.5 w-3.5" />
                Places occupées
              </span>
              <span className="font-bold">
                {activity.participantsCount} / {activity.maxParticipants} • {activity.budgetLabel}
              </span>
            </div>
            <div
              className="h-2 w-full overflow-hidden rounded-full"
              style={{ backgroundColor: dark ? 'rgba(255,255,255,0.14)' : 'rgba(28,27,24,0.1)' }}
            >
              <div
                className="h-full rounded-full bg-[#0E7C7B]"
                style={{ width: `${fillPct}%` }}
              />
            </div>
          </div>
        </div>

        {/* Description & Conditions */}
        <div
          className="space-y-2 rounded-2xl border p-3"
          style={{ backgroundColor: surface, borderColor }}
        >
          <h4 className="text-xs font-extrabold uppercase tracking-wide" style={{ color: primary }}>
            À propos de la sortie
          </h4>
          <p className="text-xs leading-relaxed" style={{ color: textPrimary }}>
            {activity.description}
          </p>
          <div
            className="rounded-xl p-2.5 text-[11px]"
            style={{ backgroundColor: dark ? '#20282B' : '#F4EFE7', color: textMuted }}
          >
            <strong style={{ color: textPrimary }}>Prévoir :</strong> {activity.conditions}
          </div>
        </div>

        {/* Join CTA */}
        <button
          type="button"
          onClick={() => onJoinAction(activity.id)}
          className="flex h-12 w-full items-center justify-center gap-2 rounded-2xl text-xs font-extrabold text-white shadow-sm transition hover:opacity-95 cursor-pointer"
          style={{
            backgroundColor:
              activity.joinState === 'joined'
                ? '#2E6F40'
                : activity.joinState === 'pending'
                ? '#0E7C7B'
                : '#D94E2E',
          }}
        >
          {activity.joinState === 'joined' ? (
            <>
              <Check className="h-4 w-4" />
              Inscrit à la sortie (Ouvrir le chat)
            </>
          ) : activity.joinState === 'pending' ? (
            <>
              <Clock className="h-4 w-4" />
              Demande envoyée • En attente de validation
            </>
          ) : (
            'Demander à rejoindre cette sortie'
          )}
        </button>

        {/* Verified Reviews */}
        <div
          className="space-y-2.5 rounded-2xl border p-3"
          style={{ backgroundColor: surface, borderColor }}
        >
          <div className="flex items-center justify-between">
            <h4 className="text-xs font-extrabold uppercase tracking-wide">
              Avis vérifiés ({activity.reviews.length})
            </h4>
            <span className="text-[11px]" style={{ color: textMuted }}>
              Participants confirmés
            </span>
          </div>

          {activity.reviews.length === 0 ? (
            <p className="text-xs" style={{ color: textMuted }}>
              Aucun avis encore déposé sur cette sortie.
            </p>
          ) : (
            <div className="space-y-2">
              {activity.reviews.map((rev) => (
                <div
                  key={rev.id}
                  className="rounded-xl p-2.5"
                  style={{ backgroundColor: dark ? '#20282B' : '#F6F2EA' }}
                >
                  <div className="flex items-center justify-between text-[11px]">
                    <span className="font-bold">{rev.authorName}</span>
                    <span className="flex items-center gap-0.5 font-bold text-[#D94E2E]">
                      <Star className="h-3 w-3 fill-current" />
                      {rev.rating}/5
                    </span>
                  </div>
                  <p className="mt-1 text-[11px] leading-snug" style={{ color: textMuted }}>
                    {rev.comment}
                  </p>
                </div>
              ))}
            </div>
          )}

          {/* Add Review Preview Form */}
          <form onSubmit={handleSubmitReview} className="space-y-2 pt-1">
            <div className="flex items-center justify-between">
              <span className="text-[11px] font-semibold">Noter cette expérience :</span>
              <div className="flex gap-1">
                {[1, 2, 3, 4, 5].map((star) => (
                  <button
                    key={star}
                    type="button"
                    onClick={() => setReviewRating(star)}
                    className="cursor-pointer"
                    aria-label={`Donner ${star} étoiles`}
                  >
                    <Star
                      className="h-4 w-4"
                      fill={star <= reviewRating ? '#D94E2E' : 'none'}
                      color={star <= reviewRating ? '#D94E2E' : textMuted}
                    />
                  </button>
                ))}
              </div>
            </div>
            <div className="flex gap-1.5">
              <input
                type="text"
                value={reviewText}
                onChange={(e) => setReviewText(e.target.value)}
                placeholder="Laisser un avis rapide..."
                className="min-w-0 flex-1 rounded-xl border px-3 py-2 text-xs outline-none"
                style={{
                  backgroundColor: dark ? '#101415' : '#FBF8F3',
                  borderColor,
                  color: textPrimary,
                }}
              />
              <button
                type="submit"
                className="rounded-xl bg-[#0E7C7B] px-3 text-xs font-bold text-white cursor-pointer"
              >
                Publier
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  );
};

/* 3. Chat Room Screen */
interface ChatRoomModalProps {
  thread: ChatThread;
  dark: boolean;
  onClose: () => void;
  onSendMessage: (threadId: string, text: string) => void;
}

export const ChatRoomModal: React.FC<ChatRoomModalProps> = ({
  thread,
  dark,
  onClose,
  onSendMessage,
}) => {
  const [draft, setDraft] = useState('');
  const [playingVoiceId, setPlayingVoiceId] = useState<string | null>(null);
  const [voiceSec, setVoiceSec] = useState(0);

  useEffect(() => {
    if (!playingVoiceId) return;
    const timer = window.setInterval(() => {
      setVoiceSec((s) => {
        if (s >= 18) {
          setPlayingVoiceId(null);
          return 0;
        }
        return s + 1;
      });
    }, 450);
    return () => window.clearInterval(timer);
  }, [playingVoiceId]);

  const bg = dark ? '#101415' : '#FBF8F3';
  const surface = dark ? '#181E20' : '#FFFFFF';
  const borderColor = dark ? '#2B3538' : '#E5DFD5';
  const textPrimary = dark ? '#EBE6DF' : '#1C1B18';
  const textMuted = dark ? '#A4ABA8' : '#6A655D';

  const handleSend = (e: React.FormEvent) => {
    e.preventDefault();
    if (!draft.trim()) return;
    onSendMessage(thread.id, draft.trim());
    setDraft('');
  };

  return (
    <div
      className="absolute inset-0 z-40 flex flex-col"
      style={{ backgroundColor: bg, color: textPrimary }}
    >
      {/* Top Bar */}
      <div
        className="flex items-center gap-2.5 border-b px-3 py-2.5"
        style={{ backgroundColor: surface, borderColor }}
      >
        <button
          type="button"
          onClick={onClose}
          className="flex h-9 w-9 items-center justify-center rounded-full hover:bg-black/5 cursor-pointer"
          aria-label="Retour aux messages"
        >
          <ArrowLeft className="h-5 w-5" />
        </button>
        <div
          className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full text-xs font-extrabold text-white"
          style={{ backgroundColor: thread.avatarTone }}
        >
          {thread.avatarInitials}
        </div>
        <div className="min-w-0 flex-1">
          <p className="truncate text-xs font-extrabold">{thread.title}</p>
          <p className="truncate text-[10px]" style={{ color: textMuted }}>
            {thread.subtitle}
          </p>
        </div>
      </div>

      {/* Messages Stream */}
      <div className="alon-scroll flex-1 space-y-2.5 overflow-y-auto p-3">
        {thread.messages.map((msg) => (
          <div
            key={msg.id}
            className={`flex flex-col ${msg.isMe ? 'items-end' : 'items-start'}`}
          >
            {!msg.isMe && (
              <span className="mb-0.5 px-1 text-[10px] font-semibold" style={{ color: textMuted }}>
                {msg.senderName}
              </span>
            )}
            <div
              className="max-w-[82%] rounded-2xl px-3 py-2 text-xs shadow-xs"
              style={{
                backgroundColor: msg.isMe
                  ? '#D94E2E'
                  : dark
                  ? '#1F272A'
                  : '#FFFFFF',
                color: msg.isMe ? '#FFFFFF' : textPrimary,
                border: msg.isMe ? 'none' : `1px solid ${borderColor}`,
              }}
            >
              {msg.type === 'image' && msg.image && (
                <img
                  src={msg.image}
                  alt="Photo partagée"
                  className="mb-1.5 h-28 w-full rounded-xl object-cover"
                />
              )}

              {msg.type === 'voice' ? (
                <div className="flex items-center gap-2.5 py-0.5">
                  <button
                    type="button"
                    onClick={() => {
                      if (playingVoiceId === msg.id) {
                        setPlayingVoiceId(null);
                      } else {
                        setVoiceSec(0);
                        setPlayingVoiceId(msg.id);
                      }
                    }}
                    className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-[#0E7C7B] text-white cursor-pointer"
                    aria-label="Lire le message vocal"
                  >
                    {playingVoiceId === msg.id ? (
                      <Pause className="h-3.5 w-3.5" />
                    ) : (
                      <Play className="h-3.5 w-3.5" />
                    )}
                  </button>
                  <div className="min-w-[115px]">
                    <div className="flex items-center gap-1">
                      <Mic className="h-3 w-3 text-[#0E7C7B]" />
                      <span className="text-[11px] font-bold">
                        Vocal • {playingVoiceId === msg.id ? `${voiceSec}s` : `${msg.voiceDurationSec}s`}
                      </span>
                    </div>
                    <div
                      className="mt-1 h-1.5 w-full overflow-hidden rounded-full"
                      style={{
                        backgroundColor: msg.isMe
                          ? 'rgba(255,255,255,0.28)'
                          : dark
                          ? 'rgba(255,255,255,0.18)'
                          : 'rgba(28,27,24,0.12)',
                      }}
                    >
                      <div
                        className="h-full rounded-full bg-[#0E7C7B] transition-all"
                        style={{
                          width:
                            playingVoiceId === msg.id
                              ? `${Math.round((voiceSec / 18) * 100)}%`
                              : '28%',
                        }}
                      />
                    </div>
                  </div>
                </div>
              ) : (
                <p className="leading-relaxed">{msg.text}</p>
              )}

              <p
                className="mt-1 text-right text-[9px]"
                style={{ opacity: msg.isMe ? 0.85 : 0.6 }}
              >
                {msg.timeLabel}
              </p>
            </div>
          </div>
        ))}
      </div>

      {/* Composer */}
      <form
        onSubmit={handleSend}
        className="flex items-center gap-2 border-t p-2.5"
        style={{ backgroundColor: surface, borderColor }}
      >
        <input
          type="text"
          value={draft}
          onChange={(e) => setDraft(e.target.value)}
          placeholder="Écrire aux dalons..."
          className="min-w-0 flex-1 rounded-full border px-3.5 py-2 text-xs outline-none"
          style={{
            backgroundColor: dark ? '#101415' : '#F4EFE7',
            borderColor,
            color: textPrimary,
          }}
        />
        <button
          type="submit"
          className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-[#D94E2E] text-white cursor-pointer"
          aria-label="Envoyer"
        >
          <Send className="h-4 w-4" />
        </button>
      </form>
    </div>
  );
};

/* 4. Notifications Overlay */
interface NotificationsModalProps {
  notifications: NotificationItem[];
  dark: boolean;
  onClose: () => void;
  onMarkAllRead: () => void;
}

export const NotificationsModal: React.FC<NotificationsModalProps> = ({
  notifications,
  dark,
  onClose,
  onMarkAllRead,
}) => {
  const bg = dark ? '#101415' : '#FBF8F3';
  const surface = dark ? '#181E20' : '#FFFFFF';
  const borderColor = dark ? '#2B3538' : '#E5DFD5';
  const textPrimary = dark ? '#EBE6DF' : '#1C1B18';
  const textMuted = dark ? '#A4ABA8' : '#6A655D';

  return (
    <div
      className="alon-scroll absolute inset-0 z-40 flex flex-col overflow-y-auto"
      style={{ backgroundColor: bg, color: textPrimary }}
    >
      <div
        className="flex items-center justify-between border-b px-3 py-3"
        style={{ backgroundColor: surface, borderColor }}
      >
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={onClose}
            className="flex h-9 w-9 items-center justify-center rounded-full hover:bg-black/5 cursor-pointer"
            aria-label="Fermer"
          >
            <ArrowLeft className="h-5 w-5" />
          </button>
          <div className="flex items-center gap-1.5">
            <Bell className="h-4 w-4 text-[#D94E2E]" />
            <span className="text-sm font-extrabold">Notifications</span>
          </div>
        </div>
        <button
          type="button"
          onClick={onMarkAllRead}
          className="flex items-center gap-1 text-[11px] font-bold text-[#0E7C7B] cursor-pointer"
        >
          <CheckCheck className="h-3.5 w-3.5" />
          Tout lire
        </button>
      </div>

      <div className="space-y-2 p-3">
        {notifications.map((n) => (
          <div
            key={n.id}
            className="rounded-2xl border p-3"
            style={{
              backgroundColor: n.unread
                ? dark
                  ? '#1E282B'
                  : '#FFF7F3'
                : surface,
              borderColor: n.unread ? '#D94E2E55' : borderColor,
            }}
          >
            <div className="flex items-center justify-between">
              <span className="text-xs font-extrabold">{n.title}</span>
              <span className="text-[10px]" style={{ color: textMuted }}>
                {n.timeAgo}
              </span>
            </div>
            <p className="mt-1 text-xs leading-snug" style={{ color: textMuted }}>
              {n.body}
            </p>
          </div>
        ))}
      </div>
    </div>
  );
};

/* 5. Moderation Queue Overlay */
interface ModerationModalProps {
  reports: ModerationReport[];
  dark: boolean;
  onClose: () => void;
  onResolve: (id: string, action: 'approved' | 'hidden') => void;
}

export const ModerationModal: React.FC<ModerationModalProps> = ({
  reports,
  dark,
  onClose,
  onResolve,
}) => {
  const bg = dark ? '#101415' : '#FBF8F3';
  const surface = dark ? '#181E20' : '#FFFFFF';
  const borderColor = dark ? '#2B3538' : '#E5DFD5';
  const textPrimary = dark ? '#EBE6DF' : '#1C1B18';
  const textMuted = dark ? '#A4ABA8' : '#6A655D';

  return (
    <div
      className="alon-scroll absolute inset-0 z-40 flex flex-col overflow-y-auto"
      style={{ backgroundColor: bg, color: textPrimary }}
    >
      <div
        className="flex items-center gap-2 border-b px-3 py-3"
        style={{ backgroundColor: surface, borderColor }}
      >
        <button
          type="button"
          onClick={onClose}
          className="flex h-9 w-9 items-center justify-center rounded-full hover:bg-black/5 cursor-pointer"
          aria-label="Fermer"
        >
          <ArrowLeft className="h-5 w-5" />
        </button>
        <ShieldAlert className="h-4 w-4 text-[#D94E2E]" />
        <span className="text-sm font-extrabold">Modération & Signalements</span>
      </div>

      <div className="space-y-3 p-3">
        <p className="text-xs leading-relaxed" style={{ color: textMuted }}>
          Contrôle communautaire conforme aux règles Firestore (`ModerationReport`) pour garantir des sorties fiables sur l’île.
        </p>

        {reports.map((rep) => (
          <div
            key={rep.id}
            className="space-y-2 rounded-2xl border p-3"
            style={{ backgroundColor: surface, borderColor }}
          >
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs font-extrabold">{rep.targetTitle}</span>
              <span
                className="rounded-md px-2 py-0.5 text-[10px] font-bold"
                style={{
                  backgroundColor:
                    rep.status === 'pending'
                      ? '#D94E2E22'
                      : rep.status === 'approved'
                      ? '#2E6F4022'
                      : '#6A655D22',
                  color:
                    rep.status === 'pending'
                      ? '#D94E2E'
                      : rep.status === 'approved'
                      ? '#2E6F40'
                      : textMuted,
                }}
              >
                {rep.status === 'pending'
                  ? 'À vérifier'
                  : rep.status === 'approved'
                  ? 'Conservé'
                  : 'Masqué'}
              </span>
            </div>
            <p className="text-xs" style={{ color: textMuted }}>
              Motif : {rep.reason}
            </p>
            <p className="text-[10px]" style={{ color: textMuted }}>
              Signalé par {rep.reporterHandle} • {rep.commune} • {rep.createdAt}
            </p>
            {rep.status === 'pending' && (
              <div className="flex gap-2 pt-1">
                <button
                  type="button"
                  onClick={() => onResolve(rep.id, 'approved')}
                  className="flex-1 rounded-xl border py-2 text-xs font-bold cursor-pointer"
                  style={{ borderColor, color: '#2E6F40' }}
                >
                  Valider conforme
                </button>
                <button
                  type="button"
                  onClick={() => onResolve(rep.id, 'hidden')}
                  className="flex-1 rounded-xl bg-[#D94E2E] py-2 text-xs font-bold text-white cursor-pointer"
                >
                  Masquer
                </button>
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  );
};
