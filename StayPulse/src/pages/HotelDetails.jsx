import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { hotelApi, roomApi } from "../services/api";
import {
  FALLBACK_HOTEL_IMAGE,
  FALLBACK_ROOM_IMAGE,
  getHotelDetailsGallery,
  getRoomImage
} from "../utils/hotelImages";

function getTodayIso() {
  return new Date().toISOString().split("T")[0];
}

function addDaysIso(dateStr, days) {
  const date = new Date(`${dateStr}T00:00:00`);
  date.setDate(date.getDate() + days);
  return date.toISOString().split("T")[0];
}

function HotelDetails() {
  const { id } = useParams();
  const navigate = useNavigate();

  const [hotel, setHotel] = useState(null);
  const [rooms, setRooms] = useState([]);
  const [loading, setLoading] = useState(true);
  const [checking, setChecking] = useState(false);
  const [error, setError] = useState("");
  const [availabilityMessage, setAvailabilityMessage] = useState("");

  const [activePhotoIndex, setActivePhotoIndex] = useState(0);
  const [heroImageFailed, setHeroImageFailed] = useState(false);
  const [failedRoomImages, setFailedRoomImages] = useState({});

  const [checkIn, setCheckIn] = useState(() => addDaysIso(getTodayIso(), 1));
  const [checkOut, setCheckOut] = useState(() => addDaysIso(getTodayIso(), 3));
  const [guests, setGuests] = useState(2);

  useEffect(() => {
    let active = true;

    async function loadData() {
      setLoading(true);
      setError("");
      setActivePhotoIndex(0);
      setHeroImageFailed(false);
      try {
        const [hotelRes, roomsRes] = await Promise.all([
          hotelApi.get(`/api/hotels/${id}`),
          roomApi.get(`/api/rooms/hotel/${id}`)
        ]);
        if (!active) return;
        setHotel(hotelRes.data);
        setRooms(roomsRes.data);
      } catch (err) {
        if (active) {
          setError(
            err.response?.data?.message ||
              "Unable to load hotel details and rooms."
          );
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    loadData();
    return () => {
      active = false;
    };
  }, [id]);

  const handleCheckAvailability = async (e) => {
    e.preventDefault();
    setError("");
    setAvailabilityMessage("");

    if (!checkIn || !checkOut || checkOut <= checkIn) {
      setError("Check-out date must be after check-in date.");
      return;
    }

    setChecking(true);
    try {
      const response = await roomApi.get(`/api/rooms/hotel/${id}/available`, {
        params: { checkIn, checkOut, guests }
      });
      setRooms(response.data);
      setAvailabilityMessage(
        `Showing ${response.data.length} available room(s) from ${checkIn} to ${checkOut} for ${guests} guest(s).`
      );
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Could not verify room availability. Ensure BookingService is running."
      );
    } finally {
      setChecking(false);
    }
  };

  if (loading) {
    return (
      <div className="container mt-5 text-center">
        <div className="spinner-border text-primary" role="status" />
      </div>
    );
  }

  if (!hotel) {
    return (
      <div className="container mt-5">
        <div className="alert alert-danger">
          {error || "Hotel not found."}
        </div>
        <Link to="/hotels" className="btn btn-primary">
          Back to Hotels
        </Link>
      </div>
    );
  }

  const gallery = getHotelDetailsGallery(hotel, {
    forceLocalFallback: heroImageFailed
  });
  const activePhoto = gallery[activePhotoIndex] || gallery[0];

  const amenities = hotel.amenities
    ? hotel.amenities
        .split(",")
        .map((a) => a.trim())
        .filter(Boolean)
    : [];

  return (
    <div className="container mt-4 mb-5">
      <Link to="/hotels" className="btn btn-outline-secondary btn-sm mb-3">
        ← Back to Hotels
      </Link>

      <div className="card shadow-sm overflow-hidden mb-4">
        <div className="row g-0">
          <div className="col-md-6">
            <div className="hotel-hero-media">
              <img
                src={activePhoto?.src || FALLBACK_HOTEL_IMAGE}
                alt={activePhoto?.caption || hotel.name}
                className="w-100 h-100"
                style={{ objectFit: "cover", display: "block" }}
                onError={() => {
                  if (!heroImageFailed) setHeroImageFailed(true);
                }}
              />
              {activePhoto?.isIllustrative && (
                <span className="hotel-image-caption">
                  {activePhoto.caption}
                </span>
              )}
            </div>
          </div>
          <div className="col-md-6 p-4 d-flex flex-column">
            <div className="d-flex justify-content-between align-items-start gap-2 mb-2">
              <h2 className="mb-0">{hotel.name}</h2>
              <span className="badge bg-warning text-dark fs-6 text-nowrap">
                ★ {Number(hotel.rating || 0).toFixed(1)}
              </span>
            </div>

            <p className="text-muted mb-2">
              📍 {hotel.address}, {hotel.city}
              {hotel.state ? `, ${hotel.state}` : ""} — {hotel.country}
            </p>

            {hotel.description && (
              <p className="mb-3">{hotel.description}</p>
            )}

            {amenities.length > 0 && (
              <div className="d-flex flex-wrap gap-2 mb-3">
                {amenities.map((amenity) => (
                  <span
                    key={amenity}
                    className="badge bg-light text-dark border fw-normal"
                  >
                    {amenity}
                  </span>
                ))}
              </div>
            )}

            <div className="text-success fw-bold fs-4 mb-3">
              From ₹{Number(hotel.startingPrice).toLocaleString()}
              <span className="text-muted fs-6 fw-normal"> / night</span>
            </div>

            <div className="mt-auto">
              <div className="small text-muted mb-2">
                Preview gallery (illustrative photos)
              </div>
              <div className="row g-2">
                {gallery.map((photo, idx) => (
                  <div className="col-4" key={photo.id}>
                    <button
                      type="button"
                      className={`hotel-thumb-btn w-100 ${
                        idx === activePhotoIndex ? "active" : ""
                      }`}
                      onClick={() => setActivePhotoIndex(idx)}
                      aria-label={`View ${photo.caption}`}
                    >
                      <img
                        src={photo.src}
                        alt={photo.caption}
                        className="w-100 h-100"
                        style={{ objectFit: "cover", display: "block" }}
                      />
                    </button>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>
      </div>

      <div className="card shadow-sm p-3 mb-4">
        <h5 className="mb-3">Check Room Availability</h5>
        <form
          onSubmit={handleCheckAvailability}
          className="row g-3 align-items-end"
        >
          <div className="col-md-3">
            <label
              className="form-label small text-muted"
              htmlFor="avail-checkin"
            >
              Check-In Date
            </label>
            <input
              id="avail-checkin"
              type="date"
              className="form-control"
              min={getTodayIso()}
              value={checkIn}
              onChange={(e) => setCheckIn(e.target.value)}
              required
            />
          </div>
          <div className="col-md-3">
            <label
              className="form-label small text-muted"
              htmlFor="avail-checkout"
            >
              Check-Out Date
            </label>
            <input
              id="avail-checkout"
              type="date"
              className="form-control"
              min={checkIn || getTodayIso()}
              value={checkOut}
              onChange={(e) => setCheckOut(e.target.value)}
              required
            />
          </div>
          <div className="col-md-2">
            <label
              className="form-label small text-muted"
              htmlFor="avail-guests"
            >
              Guests
            </label>
            <input
              id="avail-guests"
              type="number"
              className="form-control"
              min={1}
              max={20}
              value={guests}
              onChange={(e) => setGuests(Number(e.target.value))}
              required
            />
          </div>
          <div className="col-md-4">
            <button
              type="submit"
              className="btn btn-primary w-100"
              disabled={checking}
            >
              {checking ? "Checking..." : "Check Availability"}
            </button>
          </div>
        </form>
      </div>

      {error && <div className="alert alert-danger">{error}</div>}
      {availabilityMessage && (
        <div className="alert alert-info">{availabilityMessage}</div>
      )}

      <h4 className="mb-3">Rooms</h4>
      {rooms.length === 0 ? (
        <div className="card shadow-sm p-4 text-center text-muted">
          No rooms match the selected dates or guest count.
        </div>
      ) : (
        <div className="row g-4">
          {rooms.map((room) => {
            const roomSrc = failedRoomImages[room.id]
              ? FALLBACK_ROOM_IMAGE
              : getRoomImage(room.category, room.roomNumber);

            return (
              <div className="col-md-6" key={room.id}>
                <div className="card hotel-card h-100 p-3">
                  <div className="room-card-media mb-3">
                    <img
                      src={roomSrc}
                      alt={`Illustrative ${room.category} room interior`}
                      className="hotel-card-img"
                      loading="lazy"
                      onError={() =>
                        setFailedRoomImages((prev) => ({
                          ...prev,
                          [room.id]: true
                        }))
                      }
                    />
                    <span className="hotel-image-caption">
                      Illustrative room image
                    </span>
                  </div>

                  <div className="d-flex justify-content-between align-items-center mb-2">
                    <h5 className="mb-0">Room {room.roomNumber}</h5>
                    <span className="badge bg-primary">{room.category}</span>
                  </div>
                  <p className="text-muted small mb-2">
                    Up to {room.capacity}{" "}
                    {room.capacity === 1 ? "guest" : "guests"}
                  </p>
                  {room.description && (
                    <p className="small mb-2">{room.description}</p>
                  )}
                  {room.amenities && (
                    <p className="small text-secondary mb-3">
                      Amenities: {room.amenities}
                    </p>
                  )}
                  <div className="mt-auto d-flex justify-content-between align-items-center pt-2 border-top">
                    <div>
                      <span className="text-success fw-bold fs-5">
                        ₹{Number(room.pricePerNight).toLocaleString()}
                      </span>
                      <span className="text-muted small"> / night</span>
                    </div>
                    <button
                      type="button"
                      className="btn btn-success btn-sm px-3"
                      onClick={() =>
                        navigate(
                          `/booking/${hotel.id}/${room.id}?checkIn=${encodeURIComponent(
                            checkIn
                          )}&checkOut=${encodeURIComponent(
                            checkOut
                          )}&guests=${encodeURIComponent(guests)}`
                        )
                      }
                    >
                      Book Now
                    </button>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}

export default HotelDetails;
