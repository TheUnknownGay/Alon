import mafateHikeImg from '../assets/images/reunion_mafate_hike_1797521920506.jpg';
import lagonSunsetImg from '../assets/images/reunion_lagon_sunset_1797521918855.jpg';
import cascadeNatureImg from '../assets/images/reunion_cascade_nature_1797521920497.jpg';
import brunchOutingImg from '../assets/images/reunion_brunch_outing_1797521920569.jpg';

export type ActivityCategory =
  | 'Rando'
  | 'Plage & Lagon'
  | 'Gastronomie'
  | 'Culture'
  | 'Sport';

export interface StoryItem {
  id: string;
  authorName: string;
  authorHandle: string;
  authorInitials: string;
  avatarTone: string;
  commune: string;
  caption: string;
  image: string;
  expiresInHours: number;
  viewed: boolean;
  reactions: Record<string, number>;
}

export interface ActivityReview {
  id: string;
  authorName: string;
  authorInitials: string;
  rating: number;
  comment: string;
  createdAt: string;
}

export interface ActivityItem {
  id: string;
  title: string;
  category: ActivityCategory;
  commune: string;
  meetingPoint: string;
  dateLabel: string;
  timeLabel: string;
  organizerName: string;
  organizerHandle: string;
  organizerRating: number;
  participantsCount: number;
  maxParticipants: number;
  budgetLabel: string;
  description: string;
  conditions: string;
  image: string;
  lat: number;
  lng: number;
  isFavorite: boolean;
  joinState: 'none' | 'pending' | 'joined';
  reviews: ActivityReview[];
}

export interface FeedPost {
  id: string;
  authorName: string;
  authorHandle: string;
  authorInitials: string;
  avatarTone: string;
  commune: string;
  timeAgo: string;
  text: string;
  image: string;
  likesCount: number;
  likedByMe: boolean;
  comments: { id: string; author: string; text: string; timeAgo: string }[];
  linkedActivityId?: string;
}

export interface ChatMessage {
  id: string;
  senderName: string;
  isMe: boolean;
  type: 'text' | 'image' | 'voice';
  text?: string;
  image?: string;
  voiceDurationSec?: number;
  timeLabel: string;
}

export interface ChatThread {
  id: string;
  title: string;
  subtitle: string;
  isGroup: boolean;
  commune: string;
  unreadCount: number;
  lastTime: string;
  avatarInitials: string;
  avatarTone: string;
  messages: ChatMessage[];
}

export interface NotificationItem {
  id: string;
  type: 'request' | 'accepted' | 'message' | 'comment';
  title: string;
  body: string;
  timeAgo: string;
  unread: boolean;
}

export interface ModerationReport {
  id: string;
  targetTitle: string;
  reason: string;
  reporterHandle: string;
  commune: string;
  createdAt: string;
  status: 'pending' | 'approved' | 'hidden';
}

export const REUNION_COMMUNES: string[] = [
  'Les Avirons',
  'Bras-Panon',
  'Cilaos',
  'Entre-Deux',
  'L’Étang-Salé',
  'La Plaine-des-Palmistes',
  'La Possession',
  'Le Port',
  'Le Tampon',
  'Petite-Île',
  'Saint-André',
  'Saint-Benoît',
  'Saint-Denis',
  'Saint-Joseph',
  'Saint-Leu',
  'Saint-Louis',
  'Saint-Paul',
  'Saint-Philippe',
  'Saint-Pierre',
  'Sainte-Marie',
  'Sainte-Rose',
  'Sainte-Suzanne',
  'Salazie',
  'Trois-Bassins',
];

export const INITIAL_STORIES: StoryItem[] = [
  {
    id: 'st-1',
    authorName: 'Maëlle',
    authorHandle: '@maelle_974',
    authorInitials: 'ML',
    avatarTone: '#D94E2E',
    commune: 'Salazie',
    caption: 'Brume matinale à la cascade Blanche avant le départ vers Hell-Bourg 🌿',
    image: cascadeNatureImg,
    expiresInHours: 16,
    viewed: false,
    reactions: { '🔥': 14, '😍': 22, '🌴': 9, '🌋': 5 },
  },
  {
    id: 'st-2',
    authorName: 'Luciano',
    authorHandle: '@luciano_trail',
    authorInitials: 'LT',
    avatarTone: '#0E7C7B',
    commune: 'Mafate / Saint-Paul',
    caption: 'Crête du Maïdo au lever du jour — groupe au complet !',
    image: mafateHikeImg,
    expiresInHours: 11,
    viewed: false,
    reactions: { '🔥': 31, '👏': 18, '🌋': 12 },
  },
  {
    id: 'st-3',
    authorName: 'Inès',
    authorHandle: '@ines_lagon',
    authorInitials: 'IN',
    avatarTone: '#2E6F40',
    commune: 'Saint-Paul',
    caption: 'Session paddle dorée à L’Ermitage avec les dalons de la semaine dernière.',
    image: lagonSunsetImg,
    expiresInHours: 6,
    viewed: true,
    reactions: { '😍': 19, '🌴': 15 },
  },
  {
    id: 'st-4',
    authorName: 'Kévin',
    authorHandle: '@ti_dalon974',
    authorInitials: 'KP',
    avatarTone: '#8C4A27',
    commune: 'Saint-Denis',
    caption: 'Café Bourbon pointu & ananas Victoria pour lancer le brunch dominical.',
    image: brunchOutingImg,
    expiresInHours: 19,
    viewed: true,
    reactions: { '🔥': 8, '👏': 11 },
  },
];

export const INITIAL_ACTIVITIES: ActivityItem[] = [
  {
    id: 'act-1',
    title: 'Lever de soleil crête du Maïdo & Mafate',
    category: 'Rando',
    commune: 'Saint-Paul',
    meetingPoint: 'Parking Belvédère du Maïdo',
    dateLabel: 'Samedi 20 déc.',
    timeLabel: '05h30',
    organizerName: 'Luciano T.',
    organizerHandle: '@luciano_trail',
    organizerRating: 4.9,
    participantsCount: 6,
    maxParticipants: 10,
    budgetLabel: 'Gratuit • Covoiturage 5 €',
    description:
      'Sortie matinale accessible aux marcheurs réguliers (9 km, 420 m D+). Pause café chaud face au cirque de Mafate avant que les nuages ne montent.',
    conditions: 'Chaussures de trail, coupe-vent, 1,5 L d’eau et frontale conseillée.',
    image: mafateHikeImg,
    lat: -21.068,
    lng: 55.388,
    isFavorite: true,
    joinState: 'none',
    reviews: [
      {
        id: 'rev-1',
        authorName: 'Camille B.',
        authorInitials: 'CB',
        rating: 5,
        comment: 'Organisation impeccable, rythme bienveillant et covoiturage depuis Saint-Denis au top.',
        createdAt: 'Il y a 5 jours',
      },
      {
        id: 'rev-2',
        authorName: 'Théo M.',
        authorInitials: 'TM',
        rating: 5,
        comment: 'Lieu de rendez-vous précis et super ambiance dans le groupe.',
        createdAt: 'Il y a 2 semaines',
      },
    ],
  },
  {
    id: 'act-2',
    title: 'Paddle & coucher de soleil au lagon de L’Ermitage',
    category: 'Plage & Lagon',
    commune: 'Saint-Paul',
    meetingPoint: 'Passe de L’Ermitage, côté filaos',
    dateLabel: 'Dimanche 21 déc.',
    timeLabel: '16h45',
    organizerName: 'Inès R.',
    organizerHandle: '@ines_lagon',
    organizerRating: 4.8,
    participantsCount: 7,
    maxParticipants: 12,
    budgetLabel: '12 € location / Gratuit si équipé',
    description:
      'Balade calme sur le lagon en fin d’après-midi suivie d’un apéro partagé sur la plage. Débutants bienvenus, conseils d’équilibre inclus.',
    conditions: 'Crème solaire minérale respectueuse du récif et maillot.',
    image: lagonSunsetImg,
    lat: -21.084,
    lng: 55.225,
    isFavorite: false,
    joinState: 'joined',
    reviews: [
      {
        id: 'rev-3',
        authorName: 'Kévin P.',
        authorInitials: 'KP',
        rating: 5,
        comment: 'Moment magique au coucher du soleil, tout le monde s’entraide.',
        createdAt: 'Il y a 1 semaine',
      },
    ],
  },
  {
    id: 'act-3',
    title: 'Brunch péi sur varangue panoramique',
    category: 'Gastronomie',
    commune: 'Cilaos',
    meetingPoint: 'Sentier de la Roche Merveilleuse',
    dateLabel: 'Dimanche 21 déc.',
    timeLabel: '10h00',
    organizerName: 'Kévin P.',
    organizerHandle: '@ti_dalon974',
    organizerRating: 4.9,
    participantsCount: 5,
    maxParticipants: 8,
    budgetLabel: '18 € / pers.',
    description:
      'Table conviviale autour des produits de l’île : ananas Victoria, café Bourbon pointu, confitures maison et vue directe sur le Piton des Neiges.',
    conditions: 'Merci de signaler toute allergie alimentaire dans le chat de groupe.',
    image: brunchOutingImg,
    lat: -21.136,
    lng: 55.471,
    isFavorite: false,
    joinState: 'none',
    reviews: [],
  },
  {
    id: 'act-4',
    title: 'Baignade & photo à la cascade de Salazie',
    category: 'Rando',
    commune: 'Salazie',
    meetingPoint: 'Mairie de Hell-Bourg',
    dateLabel: 'Mardi 23 déc.',
    timeLabel: '08h30',
    organizerName: 'Maëlle L.',
    organizerHandle: '@maelle_974',
    organizerRating: 4.7,
    participantsCount: 4,
    maxParticipants: 9,
    budgetLabel: 'Gratuit',
    description:
      'Petite boucle fraîcheur au cœur de la forêt de fougères arborescentes avec pause baignade dans le bassin émeraude.',
    conditions: 'Sandales aquatiques ou baskets qui tiennent sur roche humide.',
    image: cascadeNatureImg,
    lat: -21.064,
    lng: 55.52,
    isFavorite: true,
    joinState: 'pending',
    reviews: [],
  },
  {
    id: 'act-5',
    title: 'Soirée Maloya acoustique & partage',
    category: 'Culture',
    commune: 'Saint-Pierre',
    meetingPoint: 'Front de mer — Kiosque Terre-Sainte',
    dateLabel: 'Vendredi 26 déc.',
    timeLabel: '19h00',
    organizerName: 'Daryl S.',
    organizerHandle: '@daryl_sud',
    organizerRating: 4.8,
    participantsCount: 11,
    maxParticipants: 16,
    budgetLabel: 'Gratuit',
    description:
      'Rencontre ouverte sur le front de mer de Terre-Sainte autour du kayamb, roulèr et échanges entre nouveaux arrivants et locaux.',
    conditions: 'Bonne humeur et de quoi s’asseoir sur les galets.',
    image: lagonSunsetImg,
    lat: -21.341,
    lng: 55.479,
    isFavorite: false,
    joinState: 'none',
    reviews: [],
  },
  {
    id: 'act-6',
    title: 'Footing & renforcement au Barachois',
    category: 'Sport',
    commune: 'Saint-Denis',
    meetingPoint: 'Canons du Barachois',
    dateLabel: 'Jeudi 25 déc.',
    timeLabel: '17h30',
    organizerName: 'Sébastien V.',
    organizerHandle: '@seb_run974',
    organizerRating: 4.9,
    participantsCount: 8,
    maxParticipants: 15,
    budgetLabel: 'Gratuit',
    description:
      'Footing doux 6 km le long du littoral nord face à l’océan, accessible tous niveaux (allure 6’30/km) suivi d’étirements.',
    conditions: 'Baskets de running et gourde.',
    image: mafateHikeImg,
    lat: -20.876,
    lng: 55.448,
    isFavorite: false,
    joinState: 'none',
    reviews: [],
  },
];

export const INITIAL_POSTS: FeedPost[] = [
  {
    id: 'post-1',
    authorName: 'Luciano T.',
    authorHandle: '@luciano_trail',
    authorInitials: 'LT',
    avatarTone: '#0E7C7B',
    commune: 'Saint-Paul',
    timeAgo: 'Il y a 2 h',
    text: 'Mer de nuages incroyable sur Mafate ce matin. On remet ça samedi prochain à 05h30, il reste 4 places dans la sortie !',
    image: mafateHikeImg,
    likesCount: 38,
    likedByMe: false,
    linkedActivityId: 'act-1',
    comments: [
      {
        id: 'c-1',
        author: 'Maëlle L.',
        text: 'La lumière sur les pitons est dingue 😍 je m’inscris pour samedi !',
        timeAgo: 'Il y a 1 h',
      },
      {
        id: 'c-2',
        author: 'Sébastien V.',
        text: 'Je pars de Saint-Denis avec 3 places en voiture si besoin.',
        timeAgo: 'Il y a 42 min',
      },
    ],
  },
  {
    id: 'post-2',
    authorName: 'Kévin P.',
    authorHandle: '@ti_dalon974',
    authorInitials: 'KP',
    avatarTone: '#D94E2E',
    commune: 'Cilaos',
    timeAgo: 'Hier',
    text: 'Merci à toute l’équipe pour ce brunch péi face aux remparts de Cilaos. Les rencontres simples sont toujours les meilleures.',
    image: brunchOutingImg,
    likesCount: 54,
    likedByMe: true,
    linkedActivityId: 'act-3',
    comments: [
      {
        id: 'c-3',
        author: 'Inès R.',
        text: 'Le meilleur café Bourbon que j’ai bu sur l’île 👌',
        timeAgo: 'Il y a 18 h',
      },
    ],
  },
];

export const INITIAL_CHATS: ChatThread[] = [
  {
    id: 'chat-1',
    title: 'Paddle & coucher de soleil',
    subtitle: 'Groupe sortie • 7 participants',
    isGroup: true,
    commune: 'Saint-Paul',
    unreadCount: 2,
    lastTime: '14:18',
    avatarInitials: 'PL',
    avatarTone: '#0E7C7B',
    messages: [
      {
        id: 'm-1',
        senderName: 'Inès R.',
        isMe: false,
        type: 'text',
        text: 'Salut la team ! Le lagon est super calme aujourd’hui, on se retrouve près des deux grands filaos à 16h45.',
        timeLabel: '14:02',
      },
      {
        id: 'm-2',
        senderName: 'Inès R.',
        isMe: false,
        type: 'voice',
        voiceDurationSec: 18,
        timeLabel: '14:04',
      },
      {
        id: 'm-3',
        senderName: 'Moi',
        isMe: true,
        type: 'text',
        text: 'Top merci Inès ! J’apporte des samoussas et de l’eau fraîche pour après la session.',
        timeLabel: '14:12',
      },
      {
        id: 'm-4',
        senderName: 'Daryl S.',
        isMe: false,
        type: 'image',
        image: lagonSunsetImg,
        text: 'Aperçu de la plage en direct — zéro vent !',
        timeLabel: '14:18',
      },
    ],
  },
  {
    id: 'chat-2',
    title: 'Crête du Maïdo • Covoit',
    subtitle: 'Groupe sortie • 6 participants',
    isGroup: true,
    commune: 'Saint-Denis',
    unreadCount: 0,
    lastTime: 'Hier',
    avatarInitials: 'CM',
    avatarTone: '#2E6F40',
    messages: [
      {
        id: 'm-5',
        senderName: 'Luciano T.',
        isMe: false,
        type: 'text',
        text: 'Départ du Barachois à 04h20 pile pour être au parking avant le lever du jour.',
        timeLabel: 'Hier',
      },
    ],
  },
  {
    id: 'chat-3',
    title: 'Maëlle L.',
    subtitle: 'Message privé • Salazie',
    isGroup: false,
    commune: 'Salazie',
    unreadCount: 1,
    lastTime: '11:40',
    avatarInitials: 'ML',
    avatarTone: '#D94E2E',
    messages: [
      {
        id: 'm-6',
        senderName: 'Maëlle L.',
        isMe: false,
        type: 'text',
        text: 'Ta demande pour la sortie cascade à Salazie est bien reçue, je valide dès que je rentre !',
        timeLabel: '11:40',
      },
    ],
  },
];

export const INITIAL_NOTIFICATIONS: NotificationItem[] = [
  {
    id: 'n-1',
    type: 'accepted',
    title: 'Inscription confirmée',
    body: 'Inès R. a validé ta place pour « Paddle & coucher de soleil » à L’Ermitage.',
    timeAgo: 'Il y a 18 min',
    unread: true,
  },
  {
    id: 'n-2',
    type: 'message',
    title: 'Nouveau message vocal',
    body: 'Inès R. a envoyé un audio (18s) dans le groupe Paddle & coucher de soleil.',
    timeAgo: 'Il y a 32 min',
    unread: true,
  },
  {
    id: 'n-3',
    type: 'comment',
    title: 'Nouveau commentaire',
    body: 'Maëlle L. a commenté votre souvenir à Cilaos.',
    timeAgo: 'Il y a 3 h',
    unread: false,
  },
  {
    id: 'n-4',
    type: 'request',
    title: 'Demande pour votre sortie',
    body: 'Camille B. souhaite rejoindre « Brunch péi sur varangue panoramique ».',
    timeAgo: 'Hier',
    unread: false,
  },
];

export const INITIAL_REPORTS: ModerationReport[] = [
  {
    id: 'rep-1',
    targetTitle: 'Sortie : Balade nocturne non encadrée',
    reason: 'Lieu de rendez-vous imprécis et consigne de sécurité manquante',
    reporterHandle: '@camille_974',
    commune: 'Saint-Leu',
    createdAt: 'Il y a 45 min',
    status: 'pending',
  },
  {
    id: 'rep-2',
    targetTitle: 'Commentaire sur « Soirée Maloya »',
    reason: 'Publicité commerciale hors sujet',
    reporterHandle: '@daryl_sud',
    commune: 'Saint-Pierre',
    createdAt: 'Hier',
    status: 'pending',
  },
];
