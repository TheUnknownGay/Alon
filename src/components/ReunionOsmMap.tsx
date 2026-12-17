import React, { useState } from 'react';
import { Calendar, Compass, MapPin, Navigation, Users } from 'lucide-react';
import { ActivityItem } from '../data/alonPreviewData';

interface ReunionOsmMapProps {
  activities: ActivityItem[];
  dark: boolean;
  onOpenActivity: (activity: ActivityItem) => void;
}

// Bounding box of La Réunion for accurate marker projection
const MIN_LAT = -21.41;
const MAX_LAT = -20.85;
const MIN_LNG = 55.19;
const MAX_LNG = 55.87;

function projectToPercent(lat: number, lng: number) {
  const x = ((lng - MIN_LNG) / (MAX_LNG - MIN_LNG)) * 100;
  const y = ((MAX_LAT - lat) / (MAX_LAT - MIN_LAT)) * 100;
  return {
    x: Math.min(92, Math.max(8, x)),
    y: Math.min(90, Math.max(10, y)),
  };
}

export const ReunionOsmMap: React.FC<ReunionOsmMapProps> = ({
  activities,
  dark,
  onOpenActivity,
}) => {
  const [selectedId, setSelectedId] = useState<string>(activities[0]?.id ?? '');
  const [zoomLevel, setZoomLevel] = useState<number>(1);

  const selectedActivity =
    activities.find((a) => a.id === selectedId) ?? activities[0] ?? null;

  const surface = dark ? '#181E20' : '#FFFFFF';
  const mapSea = dark ? '#0F2229' : '#D9EEF2';
  const islandFill = dark ? '#1D2B24' : '#EAF0DE';
  const islandRelief = dark ? '#273A2F' : '#DCE7CA';
  const borderColor = dark ? '#2B3538' : '#E2DBD0';
  const textPrimary = dark ? '#EBE6DF' : '#1C1B18';
  const textMuted = dark ? '#A4ABA8' : '#6A655D';

  const getCategoryColor = (category: ActivityItem['category']) => {
    switch (category) {
      case 'Rando':
        return '#2E6F40';
      case 'Plage & Lagon':
        return '#0E7C7B';
      case 'Gastronomie':
        return '#D94E2E';
      case 'Culture':
        return '#8C4A27';
      case 'Sport':
        return '#1E5B70';
    }
  };

  return (
    <div
      className="relative w-full overflow-hidden rounded-2xl border"
      style={{
        height: '430px',
        backgroundColor: mapSea,
        borderColor,
      }}
    >
      {/* Interactive Topographic Réunion Island Canvas */}
      <div
        className="relative h-full w-full transition-transform duration-300 ease-out"
        style={{ transform: `scale(${zoomLevel})` }}
      >
        <svg
          viewBox="0 0 400 340"
          className="h-full w-full select-none"
          aria-label="Carte OpenStreetMap interactive de La Réunion"
        >
          {/* Subtle ocean grid lines */}
          <g stroke={dark ? 'rgba(122,218,216,0.06)' : 'rgba(14,124,123,0.08)'} strokeWidth="1">
            <line x1="0" y1="85" x2="400" y2="85" />
            <line x1="0" y1="170" x2="400" y2="170" />
            <line x1="0" y1="255" x2="400" y2="255" />
            <line x1="100" y1="0" x2="100" y2="340" />
            <line x1="200" y1="0" x2="200" y2="340" />
            <line x1="300" y1="0" x2="300" y2="340" />
          </g>

          {/* La Réunion Island Silhouette */}
          <path
            d="M 150 26 C 178 24, 212 34, 240 52 C 269 70, 294 94, 326 126 C 350 151, 368 181, 366 213 C 364 242, 344 268, 314 282 C 276 300, 232 308, 188 296 C 154 286, 126 266, 98 246 C 72 227, 46 202, 41 168 C 36 135, 58 102, 86 76 C 110 52, 125 28, 150 26 Z"
            fill={islandFill}
            stroke={dark ? '#385244' : '#B9CAA2'}
            strokeWidth="2.5"
          />

          {/* Mountain Massifs & Cirques (Piton des Neiges + Fournaise) */}
          <path
            d="M 135 88 C 175 72, 224 85, 248 122 C 268 152, 250 198, 212 214 C 170 230, 126 206, 114 166 C 102 128, 108 100, 135 88 Z"
            fill={islandRelief}
            opacity="0.9"
          />
          <circle
            cx="285"
            cy="214"
            r="42"
            fill={islandRelief}
            opacity="0.85"
          />
          <circle
            cx="288"
            cy="216"
            r="14"
            fill={dark ? '#3D2722' : '#E7D1C7'}
            opacity="0.7"
          />

          {/* Main Coastal Route N1 / N2 */}
          <path
            d="M 155 36 C 112 58, 56 118, 52 166 C 48 214, 115 264, 188 286 C 254 304, 336 262, 354 202 C 364 166, 300 90, 228 50 Z"
            fill="none"
            stroke={dark ? 'rgba(255,181,163,0.28)' : 'rgba(217,78,46,0.34)'}
            strokeWidth="2"
            strokeDasharray="4 4"
          />

          {/* Key Geography Labels */}
          <g
            fontSize="9"
            fontWeight="600"
            fill={dark ? 'rgba(235,230,223,0.65)' : 'rgba(28,27,24,0.58)'}
          >
            <text x="155" y="45">Saint-Denis</text>
            <text x="54" y="138">Saint-Paul</text>
            <text x="165" y="142">Mafate</text>
            <text x="208" y="136">Salazie</text>
            <text x="176" y="182">Cilaos</text>
            <text x="260" y="220">Fournaise</text>
            <text x="168" y="278">Saint-Pierre</text>
            <text x="284" y="128">Saint-Benoît</text>
          </g>
        </svg>

        {/* Activity Markers */}
        {activities.map((activity) => {
          const { x, y } = projectToPercent(activity.lat, activity.lng);
          const isSelected = selectedActivity?.id === activity.id;
          const pinColor = getCategoryColor(activity.category);

          return (
            <button
              key={activity.id}
              type="button"
              onClick={() => setSelectedId(activity.id)}
              style={{
                left: `${x}%`,
                top: `${y}%`,
                backgroundColor: isSelected ? '#D94E2E' : pinColor,
                transform: `translate(-50%, -100%) scale(${isSelected ? 1.15 : 1})`,
              }}
              className="absolute z-10 flex items-center gap-1 rounded-full border-2 border-white px-2 py-1 text-[10px] font-bold text-white shadow-md transition-all cursor-pointer"
              title={`${activity.title} — ${activity.commune}`}
            >
              <MapPin className="h-3 w-3 shrink-0" />
              <span className="max-w-[72px] truncate">{activity.commune}</span>
            </button>
          );
        })}
      </div>

      {/* Top Left OSM Attribution + Top Right Zoom Controls */}
      <div className="pointer-events-none absolute top-2.5 left-2.5 right-2.5 flex items-start justify-between">
        <div
          className="pointer-events-auto flex items-center gap-1.5 rounded-full border px-2.5 py-1 text-[10px] font-semibold shadow-sm backdrop-blur-sm"
          style={{
            backgroundColor: dark ? 'rgba(16,20,21,0.86)' : 'rgba(255,255,255,0.9)',
            borderColor,
            color: textPrimary,
          }}
        >
          <Compass className="h-3 w-3 text-[#0E7C7B]" />
          <span>OSM La Réunion • {activities.length} sorties</span>
        </div>

        <div
          className="pointer-events-auto flex flex-col overflow-hidden rounded-xl border shadow-sm"
          style={{ backgroundColor: surface, borderColor }}
        >
          <button
            type="button"
            onClick={() => setZoomLevel((z) => Math.min(1.4, Number((z + 0.2).toFixed(1))))}
            className="px-2.5 py-1 text-xs font-bold hover:opacity-75 cursor-pointer"
            style={{ color: textPrimary }}
            aria-label="Zoomer sur la carte"
          >
            +
          </button>
          <div className="h-px w-full" style={{ backgroundColor: borderColor }} />
          <button
            type="button"
            onClick={() => setZoomLevel((z) => Math.max(1, Number((z - 0.2).toFixed(1))))}
            className="px-2.5 py-1 text-xs font-bold hover:opacity-75 cursor-pointer"
            style={{ color: textPrimary }}
            aria-label="Dézoomer sur la carte"
          >
            −
          </button>
        </div>
      </div>

      {/* Bottom Selected Activity Card Overlay */}
      {selectedActivity && (
        <div
          className="absolute bottom-2.5 left-2.5 right-2.5 z-20 flex items-center gap-2.5 rounded-2xl border p-2.5 shadow-lg"
          style={{ backgroundColor: surface, borderColor }}
        >
          <img
            src={selectedActivity.image}
            alt={selectedActivity.title}
            className="h-14 w-14 shrink-0 rounded-xl object-cover"
          />
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-1.5">
              <span
                className="rounded-md px-1.5 py-0.5 text-[10px] font-bold text-white"
                style={{ backgroundColor: getCategoryColor(selectedActivity.category) }}
              >
                {selectedActivity.category}
              </span>
              <span className="truncate text-[11px] font-medium" style={{ color: textMuted }}>
                {selectedActivity.commune}
              </span>
            </div>
            <p className="mt-0.5 truncate text-xs font-bold" style={{ color: textPrimary }}>
              {selectedActivity.title}
            </p>
            <div className="mt-0.5 flex items-center gap-2.5 text-[10px]" style={{ color: textMuted }}>
              <span className="flex items-center gap-1">
                <Calendar className="h-3 w-3" />
                {selectedActivity.dateLabel}
              </span>
              <span className="flex items-center gap-1">
                <Users className="h-3 w-3" />
                {selectedActivity.participantsCount}/{selectedActivity.maxParticipants}
              </span>
            </div>
          </div>
          <button
            type="button"
            onClick={() => onOpenActivity(selectedActivity)}
            className="flex h-9 shrink-0 items-center gap-1 rounded-xl bg-[#D94E2E] px-3 text-xs font-bold text-white shadow-sm hover:opacity-90 cursor-pointer"
          >
            <Navigation className="h-3 w-3" />
            Voir
          </button>
        </div>
      )}
    </div>
  );
};
