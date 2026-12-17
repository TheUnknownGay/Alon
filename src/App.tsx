import React, { useMemo, useState } from 'react';
import {
  Bell,
  Bookmark,
  Calendar,
  Camera,
  CheckCircle2,
  Compass,
  Heart,
  Home,
  List,
  Map as MapIcon,
  MapPin,
  MessageCircle,
  Moon,
  Plus,
  PlusCircle,
  RefreshCw,
  Search,
  ShieldCheck,
  Smartphone,
  Sparkles,
  Star,
  Sun,
  User,
  Users,
} from 'lucide-react';
import {
  ActivityCategory,
  ActivityItem,
  ChatThread,
  FeedPost,
  INITIAL_ACTIVITIES,
  INITIAL_CHATS,
  INITIAL_NOTIFICATIONS,
  INITIAL_POSTS,
  INITIAL_REPORTS,
  INITIAL_STORIES,
  ModerationReport,
  NotificationItem,
  REUNION_COMMUNES,
  StoryItem,
} from './data/alonPreviewData';
import { ReunionOsmMap } from './components/ReunionOsmMap';
import {
  ActivityDetailModal,
  ChatRoomModal,
  ModerationModal,
  NotificationsModal,
  StoryViewerModal,
} from './components/AlonOverlays';

type MainTab = 'home' | 'explore' | 'create' | 'messages' | 'profile';

export function App() {
  const [dark, setDark] = useState(false);
  const [activeTab, setActiveTab] = useState<MainTab>('home');

  // App state
  const [stories, setStories] = useState<StoryItem[]>(INITIAL_STORIES);
  const [activities, setActivities] = useState<ActivityItem[]>(INITIAL_ACTIVITIES);
  const [posts, setPosts] = useState<FeedPost[]>(INITIAL_POSTS);
  const [chats, setChats] = useState<ChatThread[]>(INITIAL_CHATS);
  const [notifications, setNotifications] = useState<NotificationItem[]>(INITIAL_NOTIFICATIONS);
  const [reports, setReports] = useState<ModerationReport[]>(INITIAL_REPORTS);

  // Filters & view switches
  const [homeFilter, setHomeFilter] = useState<'all' | 'posts' | 'activities'>('all');
  const [exploreView, setExploreView] = useState<'list' | 'map'>('list');
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedCommune, setSelectedCommune] = useState<string>('Toutes');
  const [selectedCategory, setSelectedCategory] = useState<string>('Toutes');
  const [onlyFavorites, setOnlyFavorites] = useState(false);
  const [chatFilter, setChatFilter] = useState<'all' | 'groups' | 'dm'>('all');
  const [expandedCommentsPostId, setExpandedCommentsPostId] = useState<string | null>(null);
  const [commentDraft, setCommentDraft] = useState('');

  // Overlays & modals
  const [storyViewerIndex, setStoryViewerIndex] = useState<number | null>(null);
  const [detailActivityId, setDetailActivityId] = useState<string | null>(null);
  const [activeChatId, setActiveChatId] = useState<string | null>(null);
  const [showNotifications, setShowNotifications] = useState(false);
  const [showModeration, setShowModeration] = useState(false);
  const [toastMessage, setToastMessage] = useState<string | null>(null);
  const [refreshing, setRefreshing] = useState(false);

  // Create outing form state
  const [newTitle, setNewTitle] = useState('');
  const [newCategory, setNewCategory] = useState<ActivityCategory>('Rando');
  const [newCommune, setNewCommune] = useState('Saint-Denis');
  const [newMeetingPoint, setNewMeetingPoint] = useState('');
  const [newDate, setNewDate] = useState('Samedi 27 déc.');
  const [newTime, setNewTime] = useState('08h00');
  const [newMaxParticipants, setNewMaxParticipants] = useState(8);
  const [newBudget, setNewBudget] = useState('Gratuit');
  const [newDescription, setNewDescription] = useState('');

  const showToast = (msg: string) => {
    setToastMessage(msg);
    window.setTimeout(() => setToastMessage((cur) => (cur === msg ? null : cur)), 2800);
  };

  // Theme tokens faithful to AlonTheme.kt
  const palette = useMemo(
    () =>
      dark
        ? {
            bg: '#101415',
            surface: '#181E20',
            surfaceAlt: '#20282B',
            border: '#2B3538',
            text: '#EBE6DF',
            textMuted: '#A4ABA8',
            primary: '#FFB5A3',
            primarySolid: '#D94E2E',
            secondary: '#7ADAD8',
            tertiary: '#95D5A6',
          }
        : {
            bg: '#FBF8F3',
            surface: '#FFFFFF',
            surfaceAlt: '#F4EFE7',
            border: '#E5DFD5',
            text: '#1C1B18',
            textMuted: '#6A655D',
            primary: '#D94E2E',
            primarySolid: '#D94E2E',
            secondary: '#0E7C7B',
            tertiary: '#2E6F40',
          },
    [dark]
  );

  const unreadNotificationsCount = notifications.filter((n) => n.unread).length;
  const unreadMessagesCount = chats.reduce((acc, c) => acc + c.unreadCount, 0);

  const filteredActivities = useMemo(() => {
    return activities.filter((act) => {
      if (onlyFavorites && !act.isFavorite) return false;
      if (selectedCommune !== 'Toutes' && act.commune !== selectedCommune) return false;
      if (selectedCategory !== 'Toutes' && act.category !== selectedCategory) return false;
      if (searchQuery.trim()) {
        const q = searchQuery.toLowerCase();
        const match =
          act.title.toLowerCase().includes(q) ||
          act.commune.toLowerCase().includes(q) ||
          act.meetingPoint.toLowerCase().includes(q) ||
          act.category.toLowerCase().includes(q);
        if (!match) return false;
      }
      return true;
    });
  }, [activities, onlyFavorites, selectedCommune, selectedCategory, searchQuery]);

  const filteredChats = useMemo(() => {
    if (chatFilter === 'groups') return chats.filter((c) => c.isGroup);
    if (chatFilter === 'dm') return chats.filter((c) => !c.isGroup);
    return chats;
  }, [chats, chatFilter]);

  const detailActivity = useMemo(
    () => activities.find((a) => a.id === detailActivityId) ?? null,
    [activities, detailActivityId]
  );

  const activeChat = useMemo(
    () => chats.find((c) => c.id === activeChatId) ?? null,
    [chats, activeChatId]
  );

  // Interactions
  const handleRefresh = () => {
    setRefreshing(true);
    window.setTimeout(() => {
      setRefreshing(false);
      showToast('Flux actualisé pour La Réunion');
    }, 500);
  };

  const toggleFavorite = (id: string) => {
    setActivities((prev) =>
      prev.map((a) => (a.id === id ? { ...a, isFavorite: !a.isFavorite } : a))
    );
  };

  const handleJoinAction = (id: string) => {
    const target = activities.find((a) => a.id === id);
    if (!target) return;

    if (target.joinState === 'joined') {
      setDetailActivityId(null);
      setActiveTab('messages');
      setActiveChatId(chats[0]?.id ?? null);
      return;
    }

    setActivities((prev) =>
      prev.map((a) => {
        if (a.id !== id) return a;
        if (a.joinState === 'none') {
          showToast('Demande de participation envoyée');
          return { ...a, joinState: 'pending' };
        }
        return a;
      })
    );
  };

  const handleAddReview = (id: string, rating: number, comment: string) => {
    setActivities((prev) =>
      prev.map((a) =>
        a.id === id
          ? {
              ...a,
              reviews: [
                {
                  id: `rev-${Date.now()}`,
                  authorName: 'Kévin P. (Vous)',
                  authorInitials: 'KP',
                  rating,
                  comment,
                  createdAt: 'À l’instant',
                },
                ...a.reviews,
              ],
            }
          : a
      )
    );
    showToast('Avis vérifié publié');
  };

  const togglePostLike = (postId: string) => {
    setPosts((prev) =>
      prev.map((p) =>
        p.id === postId
          ? {
              ...p,
              likedByMe: !p.likedByMe,
              likesCount: p.likedByMe ? p.likesCount - 1 : p.likesCount + 1,
            }
          : p
      )
    );
  };

  const handleAddComment = (postId: string) => {
    if (!commentDraft.trim()) return;
    setPosts((prev) =>
      prev.map((p) =>
        p.id === postId
          ? {
              ...p,
              comments: [
                ...p.comments,
                {
                  id: `c-${Date.now()}`,
                  author: 'Kévin P.',
                  text: commentDraft.trim(),
                  timeAgo: 'À l’instant',
                },
              ],
            }
          : p
      )
    );
    setCommentDraft('');
  };

  const handleStoryReaction = (storyId: string, emoji: string) => {
    setStories((prev) =>
      prev.map((st) =>
        st.id === storyId
          ? {
              ...st,
              viewed: true,
              reactions: {
                ...st.reactions,
                [emoji]: (st.reactions[emoji] ?? 0) + 1,
              },
            }
          : st
      )
    );
  };

  const openChatThread = (threadId: string) => {
    setChats((prev) =>
      prev.map((c) => (c.id === threadId ? { ...c, unreadCount: 0 } : c))
    );
    setActiveChatId(threadId);
  };

  const handleSendChatMessage = (threadId: string, text: string) => {
    setChats((prev) =>
      prev.map((c) =>
        c.id === threadId
          ? {
              ...c,
              lastTime: 'À l’instant',
              messages: [
                ...c.messages,
                {
                  id: `m-${Date.now()}`,
                  senderName: 'Moi',
                  isMe: true,
                  type: 'text',
                  text,
                  timeLabel: 'À l’instant',
                },
              ],
            }
          : c
      )
    );
  };

  const handleCreateActivity = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newTitle.trim() || !newMeetingPoint.trim()) {
      showToast('Renseignez un titre et un lieu de rendez-vous');
      return;
    }

    const created: ActivityItem = {
      id: `act-${Date.now()}`,
      title: newTitle.trim(),
      category: newCategory,
      commune: newCommune,
      meetingPoint: newMeetingPoint.trim(),
      dateLabel: newDate,
      timeLabel: newTime,
      organizerName: 'Kévin P.',
      organizerHandle: '@ti_dalon974',
      organizerRating: 4.9,
      participantsCount: 1,
      maxParticipants: newMaxParticipants,
      budgetLabel: newBudget || 'Gratuit',
      description:
        newDescription.trim() ||
        'Sortie proposée depuis l’aperçu interactif Alon pour rencontrer les membres autour de La Réunion.',
      conditions: 'Bonne humeur et ponctualité au point de rendez-vous.',
      image: INITIAL_ACTIVITIES[0].image,
      lat: -20.89 + (Math.random() - 0.5) * 0.25,
      lng: 55.47 + (Math.random() - 0.5) * 0.25,
      isFavorite: false,
      joinState: 'joined',
      reviews: [],
    };

    setActivities((prev) => [created, ...prev]);
    setNewTitle('');
    setNewMeetingPoint('');
    setNewDescription('');
    setActiveTab('explore');
    setExploreView('list');
    showToast(`Sortie publiée à ${newCommune} !`);
  };

  const organizerCriteria = [
    { label: 'Organisation', score: 4.9 },
    { label: 'Communication', score: 4.8 },
    { label: 'Ponctualité', score: 4.9 },
    { label: 'Conformité', score: 5.0 },
    { label: 'Accueil', score: 4.9 },
  ];

  const renderActivityCard = (activity: ActivityItem) => (
    <article
      key={activity.id}
      className="overflow-hidden rounded-2xl border transition hover:shadow-sm"
      style={{ backgroundColor: palette.surface, borderColor: palette.border }}
    >
      <div
        onClick={() => setDetailActivityId(activity.id)}
        className="relative h-32 cursor-pointer overflow-hidden"
      >
        <img
          src={activity.image}
          alt={activity.title}
          className="h-full w-full object-cover"
        />
        <div className="absolute inset-0 bg-gradient-to-t from-black/65 via-transparent to-black/15" />
        <div className="absolute top-2.5 left-2.5 flex items-center gap-1.5">
          <span className="rounded-lg bg-[#D94E2E] px-2 py-0.5 text-[10px] font-bold text-white">
            {activity.category}
          </span>
          <span className="rounded-lg bg-black/55 px-2 py-0.5 text-[10px] font-semibold text-white backdrop-blur-xs">
            {activity.commune}
          </span>
        </div>
        <button
          type="button"
          onClick={(e) => {
            e.stopPropagation();
            toggleFavorite(activity.id);
          }}
          className="absolute top-2 right-2 flex h-8 w-8 items-center justify-center rounded-full bg-black/45 text-white backdrop-blur-xs cursor-pointer"
          aria-label="Enregistrer en favori"
        >
          <Bookmark
            className="h-4 w-4"
            fill={activity.isFavorite ? '#FFB5A3' : 'none'}
            color={activity.isFavorite ? '#FFB5A3' : '#FFFFFF'}
          />
        </button>
        <div className="absolute bottom-2 left-2.5 right-2.5 text-white">
          <h3 className="truncate text-sm font-extrabold">{activity.title}</h3>
        </div>
      </div>

      <div
        onClick={() => setDetailActivityId(activity.id)}
        className="cursor-pointer space-y-2 p-3"
      >
        <div className="flex items-center justify-between text-[11px]" style={{ color: palette.textMuted }}>
          <span className="flex items-center gap-1 font-medium">
            <Calendar className="h-3.5 w-3.5" style={{ color: palette.primary }} />
            {activity.dateLabel} • {activity.timeLabel}
          </span>
          <span className="flex items-center gap-1 font-bold" style={{ color: palette.secondary }}>
            <Users className="h-3.5 w-3.5" />
            {activity.participantsCount}/{activity.maxParticipants}
          </span>
        </div>

        <div className="flex items-center justify-between gap-2 text-[11px]">
          <span className="flex items-center gap-1 truncate" style={{ color: palette.textMuted }}>
            <MapPin className="h-3.5 w-3.5 shrink-0" />
            <span className="truncate">{activity.meetingPoint}</span>
          </span>
          <span className="shrink-0 font-bold" style={{ color: palette.tertiary }}>
            {activity.budgetLabel}
          </span>
        </div>
      </div>
    </article>
  );

  return (
    <div
      className="min-h-screen w-full transition-colors duration-200"
      style={{
        background: dark
          ? 'radial-gradient(circle at top left, #182729 0%, #0B0E0F 58%)'
          : 'radial-gradient(circle at top left, #F6E9DE 0%, #FBF8F3 52%, #EBF3F2 100%)',
        color: palette.text,
      }}
    >
      <div className="mx-auto flex max-w-6xl flex-col gap-6 px-4 py-5 lg:grid lg:grid-cols-[1.05fr_400px] lg:items-center lg:gap-10 lg:py-8">
        {/* Left Presentation & Direct Screen Switcher */}
        <aside className="space-y-5">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2.5">
              <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-[#D94E2E] text-white shadow-sm">
                <Compass className="h-6 w-6" />
              </div>
              <div>
                <div className="flex items-center gap-2">
                  <h1 className="font-editorial text-2xl font-bold tracking-tight">Alon</h1>
                  <span
                    className="rounded-full border px-2.5 py-0.5 text-[11px] font-bold"
                    style={{
                      borderColor: palette.border,
                      backgroundColor: palette.surface,
                      color: palette.secondary,
                    }}
                  >
                    La Réunion • 974
                  </span>
                </div>
                <p className="text-xs font-medium" style={{ color: palette.textMuted }}>
                  Maquette interactive de l’application Android native (Kotlin & Jetpack Compose)
                </p>
              </div>
            </div>

            <button
              type="button"
              onClick={() => setDark((d) => !d)}
              className="flex items-center gap-2 rounded-full border px-3.5 py-2 text-xs font-bold shadow-xs transition hover:opacity-85 cursor-pointer"
              style={{
                backgroundColor: palette.surface,
                borderColor: palette.border,
                color: palette.text,
              }}
            >
              {dark ? <Sun className="h-4 w-4 text-[#FFB5A3]" /> : <Moon className="h-4 w-4 text-[#0E7C7B]" />}
              <span>{dark ? 'Thème clair' : 'Thème sombre'}</span>
            </button>
          </div>

          <div
            className="rounded-3xl border p-5 shadow-xs"
            style={{ backgroundColor: palette.surface, borderColor: palette.border }}
          >
            <p className="text-xs font-extrabold uppercase tracking-wider" style={{ color: palette.primary }}>
              Aperçu visuel global
            </p>
            <h2 className="font-editorial mt-1.5 text-xl font-bold leading-snug">
              Découvrez les 5 écrans principaux, la carte des 24 communes et les modales sociales
            </h2>
            <p className="mt-2 text-sm leading-relaxed" style={{ color: palette.textMuted }}>
              L’application finale est compilée en APK Android natif depuis le dossier <code className="font-semibold">android/</code> via GitHub Actions. Cet espace vous permet de tester directement l’ergonomie Material 3, la palette volcanique et lagon, les stories 24h et la carte OpenStreetMap de l’île.
            </p>

            {/* Quick screen launcher */}
            <div className="mt-4">
              <p className="mb-2 text-[11px] font-bold uppercase tracking-wider" style={{ color: palette.textMuted }}>
                Accès direct aux écrans
              </p>
              <div className="flex flex-wrap gap-2">
                {(
                  [
                    { id: 'home', label: 'Accueil & Stories' },
                    { id: 'explore', label: 'Explorer + Carte OSM' },
                    { id: 'create', label: 'Créer une sortie' },
                    { id: 'messages', label: 'Messages & Vocal' },
                    { id: 'profile', label: 'Profil & Notes' },
                  ] as { id: MainTab; label: string }[]
                ).map((item) => {
                  const active = activeTab === item.id;
                  return (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => {
                        setDetailActivityId(null);
                        setActiveChatId(null);
                        setShowNotifications(false);
                        setShowModeration(false);
                        setActiveTab(item.id);
                        if (item.id === 'explore') setExploreView('map');
                      }}
                      className="rounded-xl border px-3 py-1.5 text-xs font-bold transition cursor-pointer"
                      style={{
                        backgroundColor: active ? '#D94E2E' : palette.surfaceAlt,
                        borderColor: active ? '#D94E2E' : palette.border,
                        color: active ? '#FFFFFF' : palette.text,
                      }}
                    >
                      {item.label}
                    </button>
                  );
                })}
                <button
                  type="button"
                  onClick={() => setStoryViewerIndex(0)}
                  className="rounded-xl border px-3 py-1.5 text-xs font-bold transition cursor-pointer"
                  style={{
                    backgroundColor: palette.surfaceAlt,
                    borderColor: palette.border,
                    color: palette.secondary,
                  }}
                >
                  Ouvrir Story 24h
                </button>
                <button
                  type="button"
                  onClick={() => setDetailActivityId(activities[0]?.id ?? null)}
                  className="rounded-xl border px-3 py-1.5 text-xs font-bold transition cursor-pointer"
                  style={{
                    backgroundColor: palette.surfaceAlt,
                    borderColor: palette.border,
                    color: palette.tertiary,
                  }}
                >
                  Détail sortie & avis
                </button>
                <button
                  type="button"
                  onClick={() => setShowModeration(true)}
                  className="rounded-xl border px-3 py-1.5 text-xs font-bold transition cursor-pointer"
                  style={{
                    backgroundColor: palette.surfaceAlt,
                    borderColor: palette.border,
                    color: palette.text,
                  }}
                >
                  Modération
                </button>
              </div>
            </div>
          </div>

          {/* Native Android Architecture Summary */}
          <div className="grid gap-3 sm:grid-cols-3">
            <div
              className="rounded-2xl border p-3.5"
              style={{ backgroundColor: palette.surface, borderColor: palette.border }}
            >
              <Smartphone className="h-4 w-4" style={{ color: palette.primary }} />
              <p className="mt-2 text-xs font-extrabold">Kotlin & Compose</p>
              <p className="mt-0.5 text-[11px]" style={{ color: palette.textMuted }}>
                Material 3 natif, Room 2.7.0 hors-ligne et WorkManager.
              </p>
            </div>
            <div
              className="rounded-2xl border p-3.5"
              style={{ backgroundColor: palette.surface, borderColor: palette.border }}
            >
              <MapPin className="h-4 w-4" style={{ color: palette.secondary }} />
              <p className="mt-2 text-xs font-extrabold">24 Communes 974</p>
              <p className="mt-0.5 text-[11px]" style={{ color: palette.textMuted }}>
                Carte OpenStreetMap sans clé facturable et filtres par secteur.
              </p>
            </div>
            <div
              className="rounded-2xl border p-3.5"
              style={{ backgroundColor: palette.surface, borderColor: palette.border }}
            >
              <ShieldCheck className="h-4 w-4" style={{ color: palette.tertiary }} />
              <p className="mt-2 text-xs font-extrabold">Confiance & Avis</p>
              <p className="mt-0.5 text-[11px]" style={{ color: palette.textMuted }}>
                Validation des inscrits, notes multi-critères et signalements.
              </p>
            </div>
          </div>
        </aside>

        {/* Centerpiece: Interactive Android Smartphone Viewport */}
        <main className="mx-auto w-full max-w-[400px]">
          <div
            className="relative flex h-[760px] w-full flex-col overflow-hidden rounded-[36px] border-[6px] shadow-2xl"
            style={{
              backgroundColor: palette.bg,
              borderColor: dark ? '#262E31' : '#1E1D1B',
              color: palette.text,
            }}
          >
            {/* Subtle Android Status Bar */}
            <div
              className="flex h-7 shrink-0 items-center justify-between px-5 text-[10px] font-bold"
              style={{ backgroundColor: palette.surface, color: palette.textMuted }}
            >
              <span>09:41</span>
              <div
                className="h-3 w-14 rounded-full"
                style={{ backgroundColor: dark ? 'rgba(255,255,255,0.16)' : 'rgba(28,27,24,0.14)' }}
              />
              <span>5G • 92%</span>
            </div>

            {/* Material 3 TopAppBar */}
            <header
              className="flex h-14 shrink-0 items-center justify-between border-b px-3.5"
              style={{ backgroundColor: palette.surface, borderColor: palette.border }}
            >
              <div className="flex items-center gap-2">
                <div className="flex h-8 w-8 items-center justify-center rounded-xl bg-[#D94E2E] text-white">
                  <Compass className="h-4 w-4" />
                </div>
                <div>
                  <span className="font-editorial text-base font-bold leading-none">Alon</span>
                  <p className="text-[10px] font-medium" style={{ color: palette.textMuted }}>
                    Saint-Denis • La Réunion
                  </p>
                </div>
              </div>

              <div className="flex items-center gap-1">
                <button
                  type="button"
                  onClick={handleRefresh}
                  className="flex h-9 w-9 items-center justify-center rounded-full hover:bg-black/5 cursor-pointer"
                  aria-label="Actualiser"
                >
                  <RefreshCw
                    className={`h-4 w-4 ${refreshing ? 'animate-spin' : ''}`}
                    style={{ color: palette.textMuted }}
                  />
                </button>
                <button
                  type="button"
                  onClick={() => setShowNotifications(true)}
                  className="relative flex h-9 w-9 items-center justify-center rounded-full hover:bg-black/5 cursor-pointer"
                  aria-label="Notifications"
                >
                  <Bell className="h-4 w-4" style={{ color: palette.text }} />
                  {unreadNotificationsCount > 0 && (
                    <span className="absolute top-1.5 right-1.5 flex h-4 min-w-4 items-center justify-center rounded-full bg-[#D94E2E] px-1 text-[9px] font-extrabold text-white">
                      {unreadNotificationsCount}
                    </span>
                  )}
                </button>
              </div>
            </header>

            {/* Main Scrollable Screen Body */}
            <div className="alon-scroll relative flex-1 overflow-y-auto px-3 py-3">
              {/* TAB 1: ACCUEIL */}
              {activeTab === 'home' && (
                <div className="space-y-4">
                  {/* Stories 24h Carousel */}
                  <section>
                    <div className="mb-2 flex items-center justify-between">
                      <h2 className="text-xs font-extrabold uppercase tracking-wide" style={{ color: palette.textMuted }}>
                        Stories 24h sur l’île
                      </h2>
                      <button
                        type="button"
                        onClick={() => showToast('Création de Story 24h prête sur Android')}
                        className="text-[11px] font-bold cursor-pointer"
                        style={{ color: palette.primary }}
                      >
                        + Ajouter
                      </button>
                    </div>
                    <div className="no-scrollbar flex gap-3 overflow-x-auto pb-1">
                      {stories.map((st, idx) => (
                        <button
                          key={st.id}
                          type="button"
                          onClick={() => {
                            setStories((prev) =>
                              prev.map((item, i) => (i === idx ? { ...item, viewed: true } : item))
                            );
                            setStoryViewerIndex(idx);
                          }}
                          className="flex w-16 shrink-0 flex-col items-center gap-1 cursor-pointer"
                        >
                          <div
                            className="rounded-full p-[2.5px]"
                            style={{
                              background: st.viewed
                                ? palette.border
                                : 'linear-gradient(135deg, #D94E2E 0%, #0E7C7B 100%)',
                            }}
                          >
                            <div
                              className="h-14 w-14 overflow-hidden rounded-full border-2"
                              style={{ borderColor: palette.bg }}
                            >
                              <img
                                src={st.image}
                                alt={st.authorName}
                                className="h-full w-full object-cover"
                              />
                            </div>
                          </div>
                          <span className="w-full truncate text-center text-[11px] font-semibold">
                            {st.authorName}
                          </span>
                        </button>
                      ))}
                    </div>
                  </section>

                  {/* Quick Create Bar */}
                  <div className="grid grid-cols-2 gap-2">
                    <button
                      type="button"
                      onClick={() => showToast('Sélecteur photo souvenir prêt sur Android')}
                      className="flex h-10 items-center justify-center gap-1.5 rounded-xl border text-xs font-bold cursor-pointer"
                      style={{ backgroundColor: palette.surface, borderColor: palette.border }}
                    >
                      <Camera className="h-3.5 w-3.5 text-[#0E7C7B]" />
                      Souvenir
                    </button>
                    <button
                      type="button"
                      onClick={() => setActiveTab('create')}
                      className="flex h-10 items-center justify-center gap-1.5 rounded-xl bg-[#D94E2E] text-xs font-bold text-white cursor-pointer"
                    >
                      <Plus className="h-3.5 w-3.5" />
                      Proposer sortie
                    </button>
                  </div>

                  {/* Feed Filter Chips */}
                  <div className="flex gap-1.5">
                    {(
                      [
                        { id: 'all', label: 'Tout le fil' },
                        { id: 'posts', label: 'Souvenirs' },
                        { id: 'activities', label: 'Sorties à venir' },
                      ] as const
                    ).map((f) => (
                      <button
                        key={f.id}
                        type="button"
                        onClick={() => setHomeFilter(f.id)}
                        className="rounded-xl border px-3 py-1.5 text-[11px] font-bold transition cursor-pointer"
                        style={{
                          backgroundColor:
                            homeFilter === f.id ? palette.primarySolid : palette.surface,
                          borderColor:
                            homeFilter === f.id ? palette.primarySolid : palette.border,
                          color: homeFilter === f.id ? '#FFFFFF' : palette.text,
                        }}
                      >
                        {f.label}
                      </button>
                    ))}
                  </div>

                  {/* Feed Posts */}
                  {homeFilter !== 'activities' &&
                    posts.map((post) => (
                      <article
                        key={post.id}
                        className="overflow-hidden rounded-2xl border"
                        style={{ backgroundColor: palette.surface, borderColor: palette.border }}
                      >
                        <div className="flex items-center justify-between p-3 pb-2">
                          <div className="flex items-center gap-2">
                            <div
                              className="flex h-8 w-8 items-center justify-center rounded-full text-[11px] font-extrabold text-white"
                              style={{ backgroundColor: post.avatarTone }}
                            >
                              {post.authorInitials}
                            </div>
                            <div>
                              <p className="text-xs font-extrabold">{post.authorName}</p>
                              <p className="text-[10px]" style={{ color: palette.textMuted }}>
                                {post.commune} • {post.timeAgo}
                              </p>
                            </div>
                          </div>
                          {post.linkedActivityId && (
                            <button
                              type="button"
                              onClick={() => setDetailActivityId(post.linkedActivityId ?? null)}
                              className="rounded-lg px-2 py-1 text-[10px] font-bold cursor-pointer"
                              style={{
                                backgroundColor: palette.surfaceAlt,
                                color: palette.secondary,
                              }}
                            >
                              Voir la sortie
                            </button>
                          )}
                        </div>

                        <p className="px-3 pb-2.5 text-xs leading-relaxed">{post.text}</p>

                        <img
                          src={post.image}
                          alt="Souvenir La Réunion"
                          className="h-44 w-full object-cover"
                        />

                        <div className="flex items-center justify-between px-3 py-2.5">
                          <div className="flex items-center gap-4">
                            <button
                              type="button"
                              onClick={() => togglePostLike(post.id)}
                              className="flex items-center gap-1 text-xs font-bold cursor-pointer"
                              style={{ color: post.likedByMe ? '#D94E2E' : palette.textMuted }}
                            >
                              <Heart
                                className="h-4 w-4"
                                fill={post.likedByMe ? '#D94E2E' : 'none'}
                              />
                              {post.likesCount}
                            </button>
                            <button
                              type="button"
                              onClick={() =>
                                setExpandedCommentsPostId((cur) =>
                                  cur === post.id ? null : post.id
                                )
                              }
                              className="flex items-center gap-1 text-xs font-bold cursor-pointer"
                              style={{ color: palette.textMuted }}
                            >
                              <MessageCircle className="h-4 w-4" />
                              {post.comments.length}
                            </button>
                          </div>
                        </div>

                        {expandedCommentsPostId === post.id && (
                          <div
                            className="space-y-2 border-t p-3"
                            style={{
                              backgroundColor: palette.surfaceAlt,
                              borderColor: palette.border,
                            }}
                          >
                            {post.comments.map((c) => (
                              <div key={c.id} className="text-[11px]">
                                <span className="font-bold">{c.author} : </span>
                                <span style={{ color: palette.textMuted }}>{c.text}</span>
                              </div>
                            ))}
                            <div className="flex gap-1.5 pt-1">
                              <input
                                type="text"
                                value={commentDraft}
                                onChange={(e) => setCommentDraft(e.target.value)}
                                placeholder="Commenter..."
                                className="min-w-0 flex-1 rounded-xl border px-2.5 py-1.5 text-xs outline-none"
                                style={{
                                  backgroundColor: palette.surface,
                                  borderColor: palette.border,
                                }}
                              />
                              <button
                                type="button"
                                onClick={() => handleAddComment(post.id)}
                                className="rounded-xl bg-[#D94E2E] px-3 text-[11px] font-bold text-white cursor-pointer"
                              >
                                OK
                              </button>
                            </div>
                          </div>
                        )}
                      </article>
                    ))}

                  {/* Upcoming Activities */}
                  {homeFilter !== 'posts' && (
                    <section className="space-y-2.5">
                      <div className="flex items-center justify-between">
                        <h2 className="text-xs font-extrabold uppercase tracking-wide" style={{ color: palette.textMuted }}>
                          Prochaines sorties
                        </h2>
                        <button
                          type="button"
                          onClick={() => setActiveTab('explore')}
                          className="text-[11px] font-bold cursor-pointer"
                          style={{ color: palette.secondary }}
                        >
                          Tout explorer →
                        </button>
                      </div>
                      {activities.slice(0, 3).map(renderActivityCard)}
                    </section>
                  )}
                </div>
              )}

              {/* TAB 2: EXPLORER + CARTE OSM */}
              {activeTab === 'explore' && (
                <div className="space-y-3">
                  {/* Search input */}
                  <div
                    className="flex items-center gap-2 rounded-2xl border px-3 py-2"
                    style={{ backgroundColor: palette.surface, borderColor: palette.border }}
                  >
                    <Search className="h-4 w-4 shrink-0" style={{ color: palette.textMuted }} />
                    <input
                      type="text"
                      value={searchQuery}
                      onChange={(e) => setSearchQuery(e.target.value)}
                      placeholder="Rechercher rando, lagon, Cilaos..."
                      className="min-w-0 flex-1 bg-transparent text-xs outline-none"
                    />
                  </div>

                  {/* List / Map Segmented Switch */}
                  <div
                    className="grid grid-cols-2 rounded-xl border p-1"
                    style={{ backgroundColor: palette.surfaceAlt, borderColor: palette.border }}
                  >
                    <button
                      type="button"
                      onClick={() => setExploreView('list')}
                      className="flex h-8 items-center justify-center gap-1.5 rounded-lg text-xs font-bold transition cursor-pointer"
                      style={{
                        backgroundColor: exploreView === 'list' ? palette.surface : 'transparent',
                        color: exploreView === 'list' ? palette.primary : palette.textMuted,
                      }}
                    >
                      <List className="h-3.5 w-3.5" />
                      Liste ({filteredActivities.length})
                    </button>
                    <button
                      type="button"
                      onClick={() => setExploreView('map')}
                      className="flex h-8 items-center justify-center gap-1.5 rounded-lg text-xs font-bold transition cursor-pointer"
                      style={{
                        backgroundColor: exploreView === 'map' ? palette.surface : 'transparent',
                        color: exploreView === 'map' ? palette.secondary : palette.textMuted,
                      }}
                    >
                      <MapIcon className="h-3.5 w-3.5" />
                      Carte OSM
                    </button>
                  </div>

                  {/* Commune & Category Filter Row */}
                  <div className="flex items-center gap-2">
                    <select
                      value={selectedCommune}
                      onChange={(e) => setSelectedCommune(e.target.value)}
                      className="min-w-0 flex-1 rounded-xl border px-2.5 py-2 text-xs font-semibold outline-none"
                      style={{
                        backgroundColor: palette.surface,
                        borderColor: palette.border,
                        color: palette.text,
                      }}
                      aria-label="Filtrer par commune"
                    >
                      <option value="Toutes">Toutes les 24 communes</option>
                      {REUNION_COMMUNES.map((c) => (
                        <option key={c} value={c}>
                          {c}
                        </option>
                      ))}
                    </select>

                    <button
                      type="button"
                      onClick={() => setOnlyFavorites((v) => !v)}
                      className="flex items-center gap-1 rounded-xl border px-3 py-2 text-xs font-bold cursor-pointer"
                      style={{
                        backgroundColor: onlyFavorites ? '#D94E2E' : palette.surface,
                        borderColor: onlyFavorites ? '#D94E2E' : palette.border,
                        color: onlyFavorites ? '#FFFFFF' : palette.text,
                      }}
                    >
                      <Bookmark className="h-3.5 w-3.5" />
                      Favoris
                    </button>
                  </div>

                  <div className="no-scrollbar flex gap-1.5 overflow-x-auto pb-0.5">
                    {['Toutes', 'Rando', 'Plage & Lagon', 'Gastronomie', 'Culture', 'Sport'].map(
                      (cat) => (
                        <button
                          key={cat}
                          type="button"
                          onClick={() => setSelectedCategory(cat)}
                          className="shrink-0 rounded-xl border px-2.5 py-1 text-[11px] font-bold cursor-pointer"
                          style={{
                            backgroundColor:
                              selectedCategory === cat ? palette.secondary : palette.surface,
                            borderColor:
                              selectedCategory === cat ? palette.secondary : palette.border,
                            color: selectedCategory === cat ? '#FFFFFF' : palette.text,
                          }}
                        >
                          {cat}
                        </button>
                      )
                    )}
                  </div>

                  {/* Map or List Body */}
                  {exploreView === 'map' ? (
                    <ReunionOsmMap
                      activities={filteredActivities}
                      dark={dark}
                      onOpenActivity={(act) => setDetailActivityId(act.id)}
                    />
                  ) : filteredActivities.length === 0 ? (
                    <div
                      className="rounded-2xl border p-6 text-center"
                      style={{ backgroundColor: palette.surface, borderColor: palette.border }}
                    >
                      <p className="text-xs font-bold">Aucune sortie trouvée</p>
                      <p className="mt-1 text-[11px]" style={{ color: palette.textMuted }}>
                        Essayez d’élargir la commune ou les filtres.
                      </p>
                    </div>
                  ) : (
                    <div className="space-y-3">{filteredActivities.map(renderActivityCard)}</div>
                  )}
                </div>
              )}

              {/* TAB 3: CRÉER UNE SORTIE */}
              {activeTab === 'create' && (
                <form onSubmit={handleCreateActivity} className="space-y-3 pb-4">
                  <div
                    className="rounded-2xl border p-3.5"
                    style={{ backgroundColor: palette.surface, borderColor: palette.border }}
                  >
                    <h2 className="font-editorial text-base font-bold">Nouvelle sortie</h2>
                    <p className="text-[11px]" style={{ color: palette.textMuted }}>
                      Publiez une proposition dans votre commune et créez son chat de groupe.
                    </p>

                    <div className="mt-3 space-y-2.5">
                      <div>
                        <label className="mb-1 block text-[11px] font-bold">Titre de la sortie</label>
                        <input
                          type="text"
                          value={newTitle}
                          onChange={(e) => setNewTitle(e.target.value)}
                          placeholder="Ex: Coucher de soleil au Cap Lahoussaye"
                          className="w-full rounded-xl border px-3 py-2 text-xs outline-none"
                          style={{
                            backgroundColor: palette.bg,
                            borderColor: palette.border,
                          }}
                        />
                      </div>

                      <div className="grid grid-cols-2 gap-2">
                        <div>
                          <label className="mb-1 block text-[11px] font-bold">Catégorie</label>
                          <select
                            value={newCategory}
                            onChange={(e) => setNewCategory(e.target.value as ActivityCategory)}
                            className="w-full rounded-xl border px-2.5 py-2 text-xs outline-none"
                            style={{
                              backgroundColor: palette.bg,
                              borderColor: palette.border,
                            }}
                          >
                            <option value="Rando">Rando</option>
                            <option value="Plage & Lagon">Plage & Lagon</option>
                            <option value="Gastronomie">Gastronomie</option>
                            <option value="Culture">Culture</option>
                            <option value="Sport">Sport</option>
                          </select>
                        </div>

                        <div>
                          <label className="mb-1 block text-[11px] font-bold">Commune (974)</label>
                          <select
                            value={newCommune}
                            onChange={(e) => setNewCommune(e.target.value)}
                            className="w-full rounded-xl border px-2.5 py-2 text-xs outline-none"
                            style={{
                              backgroundColor: palette.bg,
                              borderColor: palette.border,
                            }}
                          >
                            {REUNION_COMMUNES.map((c) => (
                              <option key={c} value={c}>
                                {c}
                              </option>
                            ))}
                          </select>
                        </div>
                      </div>

                      <div>
                        <label className="mb-1 block text-[11px] font-bold">
                          Point de rendez-vous précis
                        </label>
                        <input
                          type="text"
                          value={newMeetingPoint}
                          onChange={(e) => setNewMeetingPoint(e.target.value)}
                          placeholder="Ex: Parking Jardin de l’État"
                          className="w-full rounded-xl border px-3 py-2 text-xs outline-none"
                          style={{
                            backgroundColor: palette.bg,
                            borderColor: palette.border,
                          }}
                        />
                      </div>

                      <div className="grid grid-cols-2 gap-2">
                        <div>
                          <label className="mb-1 block text-[11px] font-bold">Date</label>
                          <input
                            type="text"
                            value={newDate}
                            onChange={(e) => setNewDate(e.target.value)}
                            className="w-full rounded-xl border px-3 py-2 text-xs outline-none"
                            style={{
                              backgroundColor: palette.bg,
                              borderColor: palette.border,
                            }}
                          />
                        </div>
                        <div>
                          <label className="mb-1 block text-[11px] font-bold">Heure</label>
                          <input
                            type="text"
                            value={newTime}
                            onChange={(e) => setNewTime(e.target.value)}
                            className="w-full rounded-xl border px-3 py-2 text-xs outline-none"
                            style={{
                              backgroundColor: palette.bg,
                              borderColor: palette.border,
                            }}
                          />
                        </div>
                      </div>

                      <div className="grid grid-cols-2 gap-2">
                        <div>
                          <label className="mb-1 block text-[11px] font-bold">
                            Places max ({newMaxParticipants})
                          </label>
                          <input
                            type="range"
                            min={2}
                            max={20}
                            value={newMaxParticipants}
                            onChange={(e) => setNewMaxParticipants(Number(e.target.value))}
                            className="mt-2 w-full accent-[#D94E2E]"
                          />
                        </div>
                        <div>
                          <label className="mb-1 block text-[11px] font-bold">Budget</label>
                          <input
                            type="text"
                            value={newBudget}
                            onChange={(e) => setNewBudget(e.target.value)}
                            className="w-full rounded-xl border px-3 py-2 text-xs outline-none"
                            style={{
                              backgroundColor: palette.bg,
                              borderColor: palette.border,
                            }}
                          />
                        </div>
                      </div>

                      <div>
                        <label className="mb-1 block text-[11px] font-bold">Description</label>
                        <textarea
                          rows={3}
                          value={newDescription}
                          onChange={(e) => setNewDescription(e.target.value)}
                          placeholder="Ambiance, niveau sportif, covoiturage éventuel..."
                          className="w-full rounded-xl border px-3 py-2 text-xs outline-none"
                          style={{
                            backgroundColor: palette.bg,
                            borderColor: palette.border,
                          }}
                        />
                      </div>
                    </div>

                    <button
                      type="submit"
                      className="mt-3 flex h-11 w-full items-center justify-center gap-2 rounded-2xl bg-[#D94E2E] text-xs font-extrabold text-white shadow-sm cursor-pointer"
                    >
                      <Sparkles className="h-4 w-4" />
                      Publier la sortie dans Explorer
                    </button>
                  </div>
                </form>
              )}

              {/* TAB 4: MESSAGES */}
              {activeTab === 'messages' && (
                <div className="space-y-3">
                  <div className="flex gap-1.5">
                    {(
                      [
                        { id: 'all', label: 'Toutes' },
                        { id: 'groups', label: 'Groupes sortie' },
                        { id: 'dm', label: 'Privés' },
                      ] as const
                    ).map((f) => (
                      <button
                        key={f.id}
                        type="button"
                        onClick={() => setChatFilter(f.id)}
                        className="rounded-xl border px-3 py-1.5 text-[11px] font-bold cursor-pointer"
                        style={{
                          backgroundColor:
                            chatFilter === f.id ? palette.secondary : palette.surface,
                          borderColor:
                            chatFilter === f.id ? palette.secondary : palette.border,
                          color: chatFilter === f.id ? '#FFFFFF' : palette.text,
                        }}
                      >
                        {f.label}
                      </button>
                    ))}
                  </div>

                  <div className="space-y-2">
                    {filteredChats.map((chat) => {
                      const lastMsg = chat.messages[chat.messages.length - 1];
                      const previewText =
                        lastMsg?.type === 'voice'
                          ? '🎤 Message vocal (18s)'
                          : lastMsg?.type === 'image'
                          ? '📷 Photo partagée'
                          : lastMsg?.text ?? '';

                      return (
                        <button
                          key={chat.id}
                          type="button"
                          onClick={() => openChatThread(chat.id)}
                          className="flex w-full items-center gap-3 rounded-2xl border p-3 text-left transition hover:shadow-xs cursor-pointer"
                          style={{ backgroundColor: palette.surface, borderColor: palette.border }}
                        >
                          <div
                            className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full text-xs font-extrabold text-white"
                            style={{ backgroundColor: chat.avatarTone }}
                          >
                            {chat.avatarInitials}
                          </div>
                          <div className="min-w-0 flex-1">
                            <div className="flex items-center justify-between gap-2">
                              <span className="truncate text-xs font-extrabold">{chat.title}</span>
                              <span className="text-[10px]" style={{ color: palette.textMuted }}>
                                {chat.lastTime}
                              </span>
                            </div>
                            <p className="text-[10px] font-semibold" style={{ color: palette.secondary }}>
                              {chat.subtitle}
                            </p>
                            <p className="mt-0.5 truncate text-[11px]" style={{ color: palette.textMuted }}>
                              {previewText}
                            </p>
                          </div>
                          {chat.unreadCount > 0 && (
                            <span className="flex h-5 min-w-5 items-center justify-center rounded-full bg-[#D94E2E] px-1.5 text-[10px] font-extrabold text-white">
                              {chat.unreadCount}
                            </span>
                          )}
                        </button>
                      );
                    })}
                  </div>
                </div>
              )}

              {/* TAB 5: PROFIL */}
              {activeTab === 'profile' && (
                <div className="space-y-3 pb-4">
                  {/* Profile Header */}
                  <div
                    className="rounded-2xl border p-3.5"
                    style={{ backgroundColor: palette.surface, borderColor: palette.border }}
                  >
                    <div className="flex items-center gap-3">
                      <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-full bg-[#D94E2E] text-base font-extrabold text-white">
                        KP
                      </div>
                      <div className="min-w-0 flex-1">
                        <div className="flex items-center gap-1.5">
                          <h2 className="truncate text-sm font-extrabold">Kévin Payet</h2>
                          <CheckCircle2 className="h-4 w-4 shrink-0 text-[#0E7C7B]" />
                        </div>
                        <p className="text-xs font-medium" style={{ color: palette.textMuted }}>
                          @ti_dalon974 • Saint-Denis
                        </p>
                        <div className="mt-1 flex items-center gap-2 text-[11px] font-bold" style={{ color: palette.tertiary }}>
                          <span>14 sorties organisées</span>
                          <span>•</span>
                          <span>4,9 ★</span>
                        </div>
                      </div>
                    </div>
                    <p className="mt-2.5 text-xs leading-relaxed" style={{ color: palette.textMuted }}>
                      Passionné par les sentiers de Mafate, le café Bourbon et les rencontres conviviales autour du lagon.
                    </p>
                    <div className="mt-2.5 flex flex-wrap gap-1.5">
                      {['Randonnée', 'Paddle', 'Brunch péi', 'Maloya', 'Photo'].map((tag) => (
                        <span
                          key={tag}
                          className="rounded-lg px-2 py-0.5 text-[10px] font-bold"
                          style={{ backgroundColor: palette.surfaceAlt, color: palette.text }}
                        >
                          {tag}
                        </span>
                      ))}
                    </div>
                  </div>

                  {/* Multi-criteria Organizer Rating Card */}
                  <div
                    className="space-y-2 rounded-2xl border p-3.5"
                    style={{ backgroundColor: palette.surface, borderColor: palette.border }}
                  >
                    <div className="flex items-center justify-between">
                      <h3 className="text-xs font-extrabold uppercase tracking-wide" style={{ color: palette.primary }}>
                        Détail des notes organisateur
                      </h3>
                      <span className="flex items-center gap-1 text-xs font-extrabold">
                        <Star className="h-3.5 w-3.5 fill-[#D94E2E] text-[#D94E2E]" />
                        4,9 / 5
                      </span>
                    </div>
                    <div className="space-y-2 pt-1">
                      {organizerCriteria.map((item) => (
                        <div key={item.label} className="space-y-1">
                          <div className="flex items-center justify-between text-[11px]">
                            <span className="font-semibold">{item.label}</span>
                            <span className="font-bold">{item.score.toFixed(1)}</span>
                          </div>
                          <div
                            className="h-1.5 w-full overflow-hidden rounded-full"
                            style={{ backgroundColor: dark ? 'rgba(255,255,255,0.14)' : 'rgba(28,27,24,0.1)' }}
                          >
                            <div
                              className="h-full rounded-full bg-[#0E7C7B]"
                              style={{ width: `${(item.score / 5) * 100}%` }}
                            />
                          </div>
                        </div>
                      ))}
                    </div>
                  </div>

                  {/* Settings & Moderation */}
                  <div
                    className="divide-y rounded-2xl border"
                    style={{ backgroundColor: palette.surface, borderColor: palette.border }}
                  >
                    <button
                      type="button"
                      onClick={() => setDark((d) => !d)}
                      className="flex w-full items-center justify-between p-3 text-left text-xs font-bold cursor-pointer"
                    >
                      <span>Apparence : {dark ? 'Mode sombre' : 'Mode clair'}</span>
                      {dark ? (
                        <Moon className="h-4 w-4 text-[#FFB5A3]" />
                      ) : (
                        <Sun className="h-4 w-4 text-[#D94E2E]" />
                      )}
                    </button>
                    <div className="flex items-center justify-between p-3 text-xs">
                      <span className="font-bold">Cache local Room / médias</span>
                      <span className="font-semibold" style={{ color: palette.textMuted }}>
                        14 Mo / 250 Mo
                      </span>
                    </div>
                    <button
                      type="button"
                      onClick={() => setShowModeration(true)}
                      className="flex w-full items-center justify-between p-3 text-left text-xs font-bold cursor-pointer"
                    >
                      <span>Modération & signalements</span>
                      <span className="rounded-md bg-[#D94E2E]/15 px-2 py-0.5 text-[10px] font-extrabold text-[#D94E2E]">
                        {reports.filter((r) => r.status === 'pending').length} à traiter
                      </span>
                    </button>
                  </div>
                </div>
              )}
            </div>

            {/* Toast feedback inside phone */}
            {toastMessage && (
              <div className="pointer-events-none absolute bottom-16 left-4 right-4 z-30 flex justify-center">
                <div className="rounded-full bg-[#1C1B18] px-3.5 py-1.5 text-[11px] font-bold text-white shadow-lg">
                  {toastMessage}
                </div>
              </div>
            )}

            {/* Material 3 Bottom NavigationBar */}
            <nav
              className="grid h-16 shrink-0 grid-cols-5 border-t px-1"
              style={{ backgroundColor: palette.surface, borderColor: palette.border }}
              aria-label="Navigation principale Android"
            >
              {(
                [
                  { id: 'home', label: 'Accueil', icon: Home },
                  { id: 'explore', label: 'Explorer', icon: Compass },
                  { id: 'create', label: 'Créer', icon: PlusCircle },
                  { id: 'messages', label: 'Messages', icon: MessageCircle, badge: unreadMessagesCount },
                  { id: 'profile', label: 'Profil', icon: User },
                ] as {
                  id: MainTab;
                  label: string;
                  icon: React.ComponentType<{ className?: string }>;
                  badge?: number;
                }[]
              ).map((tab) => {
                const Icon = tab.icon;
                const active = activeTab === tab.id;
                return (
                  <button
                    key={tab.id}
                    type="button"
                    onClick={() => setActiveTab(tab.id)}
                    className="relative flex flex-col items-center justify-center gap-0.5 text-[10px] font-bold transition cursor-pointer"
                    style={{ color: active ? palette.primary : palette.textMuted }}
                  >
                    <div
                      className="relative flex h-7 w-11 items-center justify-center rounded-full transition"
                      style={{
                        backgroundColor: active
                          ? dark
                            ? 'rgba(255,181,163,0.16)'
                            : 'rgba(217,78,46,0.14)'
                          : 'transparent',
                      }}
                    >
                      <Icon className="h-4 w-4" />
                      {tab.badge !== undefined && tab.badge > 0 && (
                        <span className="absolute -top-0.5 right-1 flex h-4 min-w-4 items-center justify-center rounded-full bg-[#D94E2E] px-1 text-[9px] font-extrabold text-white">
                          {tab.badge}
                        </span>
                      )}
                    </div>
                    <span>{tab.label}</span>
                  </button>
                );
              })}
            </nav>

            {/* Full-screen Modals & Sub-screens inside Device */}
            {storyViewerIndex !== null && (
              <StoryViewerModal
                stories={stories}
                initialIndex={storyViewerIndex}
                onClose={() => setStoryViewerIndex(null)}
                onReact={handleStoryReaction}
              />
            )}

            {detailActivity && (
              <ActivityDetailModal
                activity={detailActivity}
                dark={dark}
                onClose={() => setDetailActivityId(null)}
                onToggleFavorite={toggleFavorite}
                onJoinAction={handleJoinAction}
                onAddReview={handleAddReview}
              />
            )}

            {activeChat && (
              <ChatRoomModal
                thread={activeChat}
                dark={dark}
                onClose={() => setActiveChatId(null)}
                onSendMessage={handleSendChatMessage}
              />
            )}

            {showNotifications && (
              <NotificationsModal
                notifications={notifications}
                dark={dark}
                onClose={() => setShowNotifications(false)}
                onMarkAllRead={() =>
                  setNotifications((prev) => prev.map((n) => ({ ...n, unread: false })))
                }
              />
            )}

            {showModeration && (
              <ModerationModal
                reports={reports}
                dark={dark}
                onClose={() => setShowModeration(false)}
                onResolve={(id, action) =>
                  setReports((prev) =>
                    prev.map((r) => (r.id === id ? { ...r, status: action } : r))
                  )
                }
              />
            )}
          </div>
        </main>
      </div>
    </div>
  );
}

export default App;
