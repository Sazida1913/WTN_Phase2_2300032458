import hotelBoutique from "../assets/hotels/hotel-boutique.jpg";
import hotelCityTower from "../assets/hotels/hotel-city-tower.jpg";
import hotelGardenResort from "../assets/hotels/hotel-garden-resort.jpg";
import hotelHeritagePalace from "../assets/hotels/hotel-heritage-palace.jpg";
import hotelLobby from "../assets/hotels/hotel-lobby.jpg";
import hotelSeafront from "../assets/hotels/hotel-seafront.jpg";
import roomDeluxe from "../assets/hotels/room-deluxe.jpg";
import roomStandard from "../assets/hotels/room-standard.jpg";
import roomSuite from "../assets/hotels/room-suite.jpg";

// Distinct hotel gallery pool stored locally in src/assets/hotels/
// Order chosen so the 8 default catalog hotels each receive a unique image.
export const HOTEL_IMAGE_POOL = [
  hotelCityTower,
  hotelBoutique,
  hotelGardenResort,
  hotelHeritagePalace,
  hotelSeafront,
  hotelLobby,
  roomDeluxe,
  roomSuite
];

// Explicit, name-based mapping so every known hotel always shows a distinct,
// thematically fitting illustrative photo regardless of search/sort order.
const HOTEL_IMAGE_MAP = [
  { match: "novotel vijayawada", src: hotelCityTower, kind: "Exterior" },
  { match: "dv manor", src: hotelLobby, kind: "Lobby" },
  { match: "eden park", src: hotelBoutique, kind: "Exterior" },
  { match: "taj krishna", src: hotelGardenResort, kind: "Exterior" },
  { match: "itc kohenur", src: roomSuite, kind: "Suite" },
  { match: "leela palace", src: hotelHeritagePalace, kind: "Exterior" },
  { match: "itc grand chola", src: roomDeluxe, kind: "Deluxe Room" },
  { match: "oberoi mumbai", src: hotelSeafront, kind: "Exterior" }
];

export const ROOM_CATEGORY_IMAGES = {
  STANDARD: roomStandard,
  DELUXE: roomDeluxe,
  EXECUTIVE: roomStandard,
  SUITE: roomSuite,
  FAMILY: roomDeluxe
};

export const FALLBACK_HOTEL_IMAGE = hotelBoutique;
export const FALLBACK_ROOM_IMAGE = roomStandard;

export const SHOWCASE_GALLERY = [
  {
    src: hotelHeritagePalace,
    title: "Grand Heritage Exteriors",
    caption: "Illustrative architectural showcase"
  },
  {
    src: hotelLobby,
    title: "Welcoming Lobbies",
    caption: "Illustrative lobby photo (CC BY-SA 4.0)"
  },
  {
    src: roomSuite,
    title: "Refined Suites & Rooms",
    caption: "Illustrative room photo (CC BY-SA 4.0)"
  }
];

function hashString(str) {
  let hash = 0;
  for (let i = 0; i < str.length; i += 1) {
    hash = (hash * 31 + str.charCodeAt(i)) >>> 0;
  }
  return hash;
}

/**
 * Resolves the display image for a hotel card/header.
 * Always marks local generic/stock assets as illustrative so they are never
 * presented as verified photos of a specific property.
 */
export function resolveHotelImage(hotel, options = { forceLocalFallback: false }) {
  if (!hotel) {
    return { src: FALLBACK_HOTEL_IMAGE, isIllustrative: true, label: "Illustrative image" };
  }

  if (!options.forceLocalFallback && hotel.imageUrl && /^https?:\/\//i.test(hotel.imageUrl)) {
    return {
      src: hotel.imageUrl,
      isIllustrative: false,
      label: null
    };
  }

  const normalizedName = (hotel.name || "").toLowerCase();
  const mapped = HOTEL_IMAGE_MAP.find((entry) => normalizedName.includes(entry.match));
  if (mapped) {
    return {
      src: mapped.src,
      isIllustrative: true,
      label: "Illustrative image"
    };
  }

  // Deterministic unique selection from local pool for any other hotel name.
  const key = `${hotel.name || ""}|${hotel.city || ""}|${hotel.id || ""}`;
  const index = hashString(key) % HOTEL_IMAGE_POOL.length;
  return {
    src: HOTEL_IMAGE_POOL[index],
    isIllustrative: true,
    label: "Illustrative image"
  };
}

/**
 * Builds a small illustrative gallery (exterior/primary, lobby, and suite)
 * for the Hotel Details page without modifying any backend APIs.
 */
export function getHotelDetailsGallery(hotel, options = { forceLocalFallback: false }) {
  const primary = resolveHotelImage(hotel, options);
  const items = [
    {
      id: "primary",
      src: primary.src,
      caption: primary.isIllustrative ? "Property view (illustrative)" : "Property photo",
      isIllustrative: primary.isIllustrative
    }
  ];

  const extras = [
    { id: "lobby", src: hotelLobby, caption: "Hotel lobby (illustrative)" },
    { id: "suite", src: roomSuite, caption: "Suite interior (illustrative)" },
    { id: "room", src: roomDeluxe, caption: "Deluxe room (illustrative)" }
  ];

  for (const extra of extras) {
    if (!items.some((item) => item.src === extra.src)) {
      items.push({ ...extra, isIllustrative: true });
    }
    if (items.length === 3) break;
  }

  return items;
}

/**
 * Resolves a local illustrative image for a room card based on room category.
 */
export function getRoomImage(category, roomNumber = "") {
  const key = (category || "").toUpperCase();
  if (ROOM_CATEGORY_IMAGES[key]) {
    return ROOM_CATEGORY_IMAGES[key];
  }
  const idx = hashString(String(roomNumber || category)) % 3;
  return [roomStandard, roomDeluxe, roomSuite][idx];
}

export { hotelCityTower, hotelHeritagePalace, hotelSeafront, hotelLobby, roomSuite, roomStandard, roomDeluxe };
