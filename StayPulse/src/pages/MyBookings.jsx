import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { ArrowLeft, CalendarCheck } from "lucide-react";
import { bookingApi } from "../services/api";

const STATUS_BADGES = {
  CONFIRMED: "bg-success",
  CHECKED_IN: "bg-primary",
  CHECKED_OUT: "bg-secondary",
  CANCELLED: "bg-danger"
};

function MyBookings() {
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [busyId, setBusyId] = useState(null);

  useEffect(() => {
    let active = true;
    bookingApi
      .get("/api/bookings/my")
      .then((response) => {
        if (active) setBookings(response.data);
      })
      .catch((err) => {
        if (active && err.response?.status !== 401) {
          setError(
            err.response?.data?.message ||
              "Unable to load booking history. Make sure BookingService is running on port 8084."
          );
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  const handleCancel = async (id) => {
    setBusyId(id);
    setError("");
    setSuccess("");
    try {
      const response = await bookingApi.patch(`/api/bookings/${id}/cancel`);
      setBookings((prev) =>
        prev.map((b) => (b.id === id ? response.data : b))
      );
      setSuccess("Booking cancelled successfully.");
    } catch (err) {
      setError(
        err.response?.data?.message || "Unable to cancel booking."
      );
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div className="container mt-4 mb-5 sp-fade-in">
      <div className="d-flex justify-content-between align-items-center mb-4 flex-wrap gap-2">
        <div>
          <Link
            to="/profile"
            className="btn btn-link text-decoration-none text-secondary ps-0 py-0 d-inline-flex align-items-center gap-1 small mb-1"
          >
            <ArrowLeft size={15} /> Back to Dashboard
          </Link>
          <h2 className="fw-bold mb-1 d-flex align-items-center gap-2">
            <CalendarCheck size={24} className="text-primary" />
            My Bookings
          </h2>
          <p className="text-muted mb-0">
            View your reservation history and manage upcoming stays
          </p>
        </div>
        <Link to="/hotels" className="btn btn-primary rounded-pill px-4">
          Book a Hotel
        </Link>
      </div>

      {error && (
        <div className="alert alert-danger py-2 small" role="alert">
          {error}
        </div>
      )}
      {success && (
        <div className="alert alert-success py-2 small" role="alert">
          {success}
        </div>
      )}

      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" role="status" />
        </div>
      ) : bookings.length === 0 ? (
        <div className="card shadow-sm p-5 text-center text-muted">
          <h5>No bookings yet</h5>
          <p className="mb-3">
            Explore approved hotels and book your first stay!
          </p>
          <div>
            <Link to="/hotels" className="btn btn-primary">
              Explore Hotels
            </Link>
          </div>
        </div>
      ) : (
        <div className="row g-3">
          {bookings.map((booking) => (
            <div className="col-12" key={booking.id}>
              <div className="card shadow-sm p-3">
                <div className="d-flex justify-content-between align-items-start flex-wrap gap-2 mb-2">
                  <div>
                    <h5 className="mb-1">
                      {booking.hotelName}{" "}
                      <span className="text-muted fw-normal fs-6">
                        ({booking.hotelCity})
                      </span>
                    </h5>
                    <div className="small text-muted">
                      Ref: <strong>{booking.bookingReference}</strong> · Room{" "}
                      {booking.roomNumber} ({booking.roomCategory})
                    </div>
                  </div>
                  <span
                    className={`badge ${STATUS_BADGES[booking.status] || "bg-secondary"} fs-6`}
                  >
                    {booking.status}
                  </span>
                </div>

                <div className="row g-2 small mb-3">
                  <div className="col-md-3">
                    <span className="text-muted">Check-In:</span>{" "}
                    <strong>{booking.checkInDate}</strong>
                  </div>
                  <div className="col-md-3">
                    <span className="text-muted">Check-Out:</span>{" "}
                    <strong>{booking.checkOutDate}</strong>
                  </div>
                  <div className="col-md-3">
                    <span className="text-muted">Guests / Nights:</span>{" "}
                    <strong>
                      {booking.guests} / {booking.nights}
                    </strong>
                  </div>
                  <div className="col-md-3">
                    <span className="text-muted">Total:</span>{" "}
                    <strong className="text-success">
                      ₹{Number(booking.totalAmount).toLocaleString()}
                    </strong>
                  </div>
                </div>

                <div className="d-flex gap-2">
                  <Link
                    to={`/booking-confirmation/${booking.id}`}
                    className="btn btn-outline-primary btn-sm rounded-pill px-3"
                  >
                    View Confirmation
                  </Link>
                  {booking.status === "CONFIRMED" && (
                    <button
                      type="button"
                      className="btn btn-outline-danger btn-sm rounded-pill px-3"
                      disabled={busyId === booking.id}
                      onClick={() => handleCancel(booking.id)}
                    >
                      {busyId === booking.id
                        ? "Cancelling..."
                        : "Cancel Booking"}
                    </button>
                  )}
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

export default MyBookings;
