import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { bookingApi } from "../services/api";

const STATUS_BADGES = {
  CONFIRMED: "bg-success",
  CHECKED_IN: "bg-primary",
  CHECKED_OUT: "bg-secondary",
  CANCELLED: "bg-danger"
};

function BookingConfirmation() {
  const { id } = useParams();
  const [booking, setBooking] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    bookingApi
      .get(`/api/bookings/${id}`)
      .then((res) => {
        if (active) setBooking(res.data);
      })
      .catch((err) => {
        if (active && err.response?.status !== 401) {
          setError(
            err.response?.data?.message || "Unable to load booking details."
          );
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [id]);

  if (loading) {
    return (
      <div className="container mt-5 text-center">
        <div className="spinner-border text-primary" role="status" />
      </div>
    );
  }

  if (!booking) {
    return (
      <div className="container mt-5">
        <div className="alert alert-danger">{error || "Booking not found."}</div>
        <Link to="/my-bookings" className="btn btn-primary">
          My Bookings
        </Link>
      </div>
    );
  }

  return (
    <div className="container mt-5 mb-5">
      <div className="row justify-content-center">
        <div className="col-md-8 col-lg-6">
          <div className="card shadow p-4">
            <div className="text-center mb-4">
              <div style={{ fontSize: "3rem" }}>✅</div>
              <h2 className="mb-1">Booking {booking.status === "CANCELLED" ? "Cancelled" : "Confirmed"}</h2>
              <p className="text-muted mb-2">
                Reference: <strong>{booking.bookingReference}</strong>
              </p>
              <span
                className={`badge ${STATUS_BADGES[booking.status] || "bg-secondary"} fs-6`}
              >
                {booking.status}
              </span>
            </div>

            <dl className="row mb-4">
              <dt className="col-sm-5 text-muted">Hotel</dt>
              <dd className="col-sm-7 fw-semibold">
                {booking.hotelName} ({booking.hotelCity})
              </dd>

              <dt className="col-sm-5 text-muted">Room</dt>
              <dd className="col-sm-7">
                {booking.roomNumber} — {booking.roomCategory}
              </dd>

              <dt className="col-sm-5 text-muted">Check-In</dt>
              <dd className="col-sm-7">{booking.checkInDate}</dd>

              <dt className="col-sm-5 text-muted">Check-Out</dt>
              <dd className="col-sm-7">{booking.checkOutDate}</dd>

              <dt className="col-sm-5 text-muted">Duration</dt>
              <dd className="col-sm-7">
                {booking.nights} {booking.nights === 1 ? "night" : "nights"}
              </dd>

              <dt className="col-sm-5 text-muted">Guests</dt>
              <dd className="col-sm-7">{booking.guests}</dd>

              <dt className="col-sm-5 text-muted">Price per Night</dt>
              <dd className="col-sm-7">
                ₹{Number(booking.pricePerNight).toLocaleString()}
              </dd>

              <dt className="col-sm-5 text-muted">Total Amount</dt>
              <dd className="col-sm-7 text-success fw-bold fs-5">
                ₹{Number(booking.totalAmount).toLocaleString()}
              </dd>

              {booking.specialRequests && (
                <>
                  <dt className="col-sm-5 text-muted">Special Requests</dt>
                  <dd className="col-sm-7">{booking.specialRequests}</dd>
                </>
              )}
            </dl>

            <div className="d-flex gap-2 justify-content-center">
              <Link to="/my-bookings" className="btn btn-primary">
                View My Bookings
              </Link>
              <Link to="/hotels" className="btn btn-outline-secondary">
                Browse Hotels
              </Link>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

export default BookingConfirmation;
