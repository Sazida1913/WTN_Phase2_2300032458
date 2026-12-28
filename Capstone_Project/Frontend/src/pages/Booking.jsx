import { useEffect, useMemo, useState } from "react";
import { Link, useNavigate, useParams, useSearchParams } from "react-router-dom";
import { bookingApi, hotelApi, roomApi } from "../services/api";

function getTodayIso() {
  return new Date().toISOString().split("T")[0];
}

function addDaysIso(dateStr, days) {
  const date = new Date(`${dateStr}T00:00:00`);
  date.setDate(date.getDate() + days);
  return date.toISOString().split("T")[0];
}

function Booking() {
  const { hotelId, roomId } = useParams();
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  const [hotel, setHotel] = useState(null);
  const [room, setRoom] = useState(null);
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState("");

  const [checkInDate, setCheckInDate] = useState(
    () => searchParams.get("checkIn") || addDaysIso(getTodayIso(), 1)
  );
  const [checkOutDate, setCheckOutDate] = useState(
    () => searchParams.get("checkOut") || addDaysIso(getTodayIso(), 3)
  );
  const [guests, setGuests] = useState(
    () => Number(searchParams.get("guests")) || 1
  );
  const [specialRequests, setSpecialRequests] = useState("");

  useEffect(() => {
    let active = true;
    Promise.all([
      hotelApi.get(`/api/hotels/${hotelId}`),
      roomApi.get(`/api/rooms/${roomId}`)
    ])
      .then(([hotelRes, roomRes]) => {
        if (!active) return;
        setHotel(hotelRes.data);
        setRoom(roomRes.data);
      })
      .catch((err) => {
        if (active) {
          setError(
            err.response?.data?.message ||
              "Unable to load hotel or room details."
          );
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [hotelId, roomId]);

  const nights = useMemo(() => {
    if (!checkInDate || !checkOutDate) return 0;
    const diff =
      (new Date(`${checkOutDate}T00:00:00`) -
        new Date(`${checkInDate}T00:00:00`)) /
      (1000 * 60 * 60 * 24);
    return diff > 0 ? Math.round(diff) : 0;
  }, [checkInDate, checkOutDate]);

  const estimatedTotal = room ? nights * Number(room.pricePerNight) : 0;

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");

    if (nights < 1) {
      setError("Check-out date must be after check-in date.");
      return;
    }
    if (room && guests > room.capacity) {
      setError(`This room supports up to ${room.capacity} guest(s).`);
      return;
    }

    setSubmitting(true);
    try {
      // Price and total amount are computed strictly server-side in BookingService.
      const response = await bookingApi.post("/api/bookings", {
        hotelId: Number(hotelId),
        roomId: Number(roomId),
        checkInDate,
        checkOutDate,
        guests: Number(guests),
        specialRequests: specialRequests.trim() || null
      });
      navigate(`/booking-confirmation/${response.data.id}`, {
        replace: true
      });
    } catch (err) {
      setError(
        err.response?.data?.message ||
          "Booking failed. Please check your dates and try again."
      );
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return (
      <div className="container mt-5 text-center">
        <div className="spinner-border text-primary" role="status" />
      </div>
    );
  }

  if (!hotel || !room) {
    return (
      <div className="container mt-5">
        <div className="alert alert-danger">{error || "Room not found."}</div>
        <Link to="/hotels" className="btn btn-primary">
          Back to Hotels
        </Link>
      </div>
    );
  }

  return (
    <div className="container mt-4 mb-5">
      <Link
        to={`/hotels/${hotelId}`}
        className="btn btn-outline-secondary btn-sm mb-3"
      >
        ← Back to {hotel.name}
      </Link>

      <div className="row g-4">
        <div className="col-lg-7">
          <div className="card shadow-sm p-4">
            <h2 className="mb-3">Complete Your Booking</h2>

            <form onSubmit={handleSubmit}>
              <div className="row g-3 mb-3">
                <div className="col-md-6">
                  <label className="form-label" htmlFor="booking-checkin">
                    Check-In Date
                  </label>
                  <input
                    id="booking-checkin"
                    type="date"
                    className="form-control"
                    min={getTodayIso()}
                    value={checkInDate}
                    onChange={(e) => setCheckInDate(e.target.value)}
                    required
                  />
                </div>
                <div className="col-md-6">
                  <label className="form-label" htmlFor="booking-checkout">
                    Check-Out Date
                  </label>
                  <input
                    id="booking-checkout"
                    type="date"
                    className="form-control"
                    min={checkInDate || getTodayIso()}
                    value={checkOutDate}
                    onChange={(e) => setCheckOutDate(e.target.value)}
                    required
                  />
                </div>
              </div>

              <div className="mb-3">
                <label className="form-label" htmlFor="booking-guests">
                  Number of Guests (Max: {room.capacity})
                </label>
                <input
                  id="booking-guests"
                  type="number"
                  className="form-control"
                  min={1}
                  max={room.capacity}
                  value={guests}
                  onChange={(e) => setGuests(Number(e.target.value))}
                  required
                />
              </div>

              <div className="mb-3">
                <label className="form-label" htmlFor="booking-requests">
                  Special Requests (Optional)
                </label>
                <textarea
                  id="booking-requests"
                  className="form-control"
                  rows={3}
                  maxLength={500}
                  value={specialRequests}
                  onChange={(e) => setSpecialRequests(e.target.value)}
                  placeholder="Early check-in, extra pillow, etc."
                />
              </div>

              {error && (
                <div className="alert alert-danger" role="alert">
                  {error}
                </div>
              )}

              <button
                type="submit"
                className="btn btn-success btn-lg w-100"
                disabled={submitting || nights < 1}
              >
                {submitting ? "Confirming Booking..." : "Confirm Booking"}
              </button>
            </form>
          </div>
        </div>

        <div className="col-lg-5">
          <div className="card shadow-sm p-4">
            <h4 className="mb-3">Stay Summary</h4>
            <p className="fw-semibold mb-1">{hotel.name}</p>
            <p className="text-muted small mb-3">📍 {hotel.city}</p>

            <dl className="row mb-3">
              <dt className="col-6 text-muted">Room</dt>
              <dd className="col-6 text-end">
                {room.roomNumber} ({room.category})
              </dd>

              <dt className="col-6 text-muted">Price per night</dt>
              <dd className="col-6 text-end">
                ₹{Number(room.pricePerNight).toLocaleString()}
              </dd>

              <dt className="col-6 text-muted">Nights</dt>
              <dd className="col-6 text-end">{nights}</dd>

              <dt className="col-6 text-muted">Guests</dt>
              <dd className="col-6 text-end">{guests}</dd>
            </dl>

            <div className="border-top pt-3 d-flex justify-content-between align-items-center">
              <span className="fw-bold fs-5">Estimated Total</span>
              <span className="text-success fw-bold fs-4">
                ₹{estimatedTotal.toLocaleString()}
              </span>
            </div>
            <p className="text-muted small mt-2 mb-0">
              Final amount is verified and calculated by the server upon
              booking.
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}

export default Booking;
