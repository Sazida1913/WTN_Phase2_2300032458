import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { hotelApi } from "../services/api";
import { FALLBACK_HOTEL_IMAGE, resolveHotelImage } from "../utils/hotelImages";

const SOURCE_BADGES = {
  STAYPULSE: { label: "StayPulse Verified", className: "bg-success" },
  GOOGLE_HOTELS: { label: "Directory Hotel", className: "bg-info text-dark" },
  OPENSTREETMAP: { label: "Real Hotel Listing", className: "bg-primary" }
};

function HotelCard({ hotel }) {
  const navigate = useNavigate();
  const [imageFailed, setImageFailed] = useState(false);
  const [onboarding, setOnboarding] = useState(false);
  const [actionError, setActionError] = useState("");

  const amenitiesList = hotel.amenities
    ? hotel.amenities
        .split(",")
        .map((a) => a.trim())
        .filter(Boolean)
        .slice(0, 5)
    : [];

  const sourceMeta =
    SOURCE_BADGES[hotel.source] || {
      label: "StayPulse Hotel",
      className: "bg-secondary"
    };

  const resolvedImage = resolveHotelImage(hotel, {
    forceLocalFallback: imageFailed
  });
  const displaySrc = resolvedImage.src || FALLBACK_HOTEL_IMAGE;

  const hasRating = hotel.rating !== null && hotel.rating !== undefined;
  const hasPrice =
    hotel.priceAvailable !== false &&
    hotel.startingPrice !== null &&
    hotel.startingPrice !== undefined;

  const handleOpenInternalBooking = async () => {
    setActionError("");
    if (hotel.bookableInternally && hotel.id) {
      navigate(`/hotels/${hotel.id}`);
      return;
    }

    setOnboarding(true);
    try {
      const response = await hotelApi.post("/api/hotels/onboard", {
        name: hotel.name,
        description: hotel.description || null,
        city: hotel.city || "Vijayawada",
        address: hotel.address || hotel.city || "City Center",
        state: hotel.state || null,
        country: hotel.country || "India",
        amenities: hotel.amenities || null,
        rating: hotel.rating != null ? Number(hotel.rating) : 4.2,
        startingPrice:
          hotel.startingPrice != null ? Number(hotel.startingPrice) : 3200,
        imageUrl: hotel.imageUrl || null
      });
      navigate(`/hotels/${response.data.id}`);
    } catch (err) {
      setActionError(
        err.response?.data?.message ||
          "Could not open room listings. Please try again."
      );
    } finally {
      setOnboarding(false);
    }
  };

  return (
    <div className="col-sm-6 col-lg-4 mb-4">
      <div className="card hotel-card h-100">
        <div className="hotel-card-media">
          <img
            src={displaySrc}
            alt={
              resolvedImage.isIllustrative
                ? `Illustrative photo representing ${hotel.name}`
                : hotel.name
            }
            className="hotel-card-img"
            loading="lazy"
            onError={() => {
              if (!imageFailed) setImageFailed(true);
            }}
          />
          <span
            className={`badge ${sourceMeta.className} position-absolute top-0 start-0 m-2 shadow-sm`}
          >
            {sourceMeta.label}
          </span>
          {resolvedImage.isIllustrative && (
            <span className="hotel-image-caption">Illustrative image</span>
          )}
        </div>

        <div className="card-body d-flex flex-column">
          <div className="d-flex justify-content-between align-items-start gap-2 mb-1">
            <h5 className="card-title mb-0">{hotel.name}</h5>
            {hasRating ? (
              <span className="badge bg-warning text-dark text-nowrap">
                ★ {Number(hotel.rating).toFixed(1)}
                {hotel.reviewCount ? ` (${hotel.reviewCount})` : ""}
              </span>
            ) : hotel.stars ? (
              <span className="badge bg-warning text-dark text-nowrap">
                {hotel.stars}★
              </span>
            ) : null}
          </div>

          <p className="text-muted small mb-2">
            📍{" "}
            {hotel.address ||
              `${hotel.city || ""}${hotel.state ? `, ${hotel.state}` : ""}`}
          </p>

          {hotel.phone && (
            <p className="text-muted small mb-2">📞 {hotel.phone}</p>
          )}

          {hotel.description && (
            <p className="card-text text-secondary small mb-3">
              {hotel.description.length > 95
                ? `${hotel.description.slice(0, 95)}...`
                : hotel.description}
            </p>
          )}

          {amenitiesList.length > 0 && (
            <div className="d-flex flex-wrap gap-1 mb-3">
              {amenitiesList.map((amenity) => (
                <span
                  key={amenity}
                  className="badge bg-light text-dark border fw-normal"
                >
                  {amenity}
                </span>
              ))}
            </div>
          )}

          <div className="mt-auto pt-2 border-top">
            {actionError && (
              <div className="text-danger small mb-2">{actionError}</div>
            )}
            <div className="d-flex justify-content-between align-items-center gap-2">
              {hasPrice ? (
                <div>
                  <span className="text-success fw-bold fs-5">
                    ₹{Number(hotel.startingPrice).toLocaleString()}
                  </span>
                  <span className="text-muted small"> / night</span>
                </div>
              ) : (
                <span className="text-muted small fw-semibold">
                  View rooms for prices
                </span>
              )}

              {hotel.bookableInternally && hotel.id ? (
                <Link
                  to={`/hotels/${hotel.id}`}
                  className="btn btn-primary btn-sm text-nowrap px-3"
                >
                  Book Now
                </Link>
              ) : (
                <button
                  type="button"
                  className="btn btn-primary btn-sm text-nowrap px-3"
                  disabled={onboarding}
                  onClick={handleOpenInternalBooking}
                >
                  {onboarding ? "Loading..." : "Book Now"}
                </button>
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

export default HotelCard;
