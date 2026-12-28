import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import {
  ArrowLeft,
  Calendar,
  CalendarCheck,
  CheckCircle2,
  Edit3,
  Hotel,
  LayoutDashboard,
  LogOut,
  Mail,
  Phone,
  Save,
  ShieldCheck,
  User,
  X,
  XCircle
} from "lucide-react";
import api, { bookingApi } from "../services/api";
import { useAuth } from "../context/useAuth";

const ROLE_BADGE_CLASSES = {
  ADMIN: "bg-danger",
  MANAGER: "bg-warning text-dark",
  CUSTOMER: "bg-primary"
};

const STATUS_BADGES = {
  CONFIRMED: "bg-success",
  CHECKED_IN: "bg-primary",
  CHECKED_OUT: "bg-secondary",
  CANCELLED: "bg-danger"
};

function getInitials(name = "") {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return "U";
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

function Profile() {
  const { user, logout, refreshProfile } = useAuth();
  const navigate = useNavigate();

  const [profile, setProfile] = useState(user);
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [bookingsError, setBookingsError] = useState("");
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const [isEditing, setIsEditing] = useState(false);
  const [editForm, setEditForm] = useState({ name: "", phone: "" });
  const [editError, setEditError] = useState("");
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    let active = true;

    async function loadDashboard() {
      try {
        const [profileRes, bookingsRes] = await Promise.allSettled([
          api.get("/api/users/me"),
          bookingApi.get("/api/bookings/my")
        ]);
        if (!active) return;

        if (profileRes.status === "fulfilled") {
          setProfile(profileRes.value.data);
          setEditForm({
            name: profileRes.value.data.name || "",
            phone: profileRes.value.data.phone || ""
          });
          setError("");
        } else if (profileRes.reason?.response?.status !== 401) {
          setError(
            profileRes.reason?.response?.data?.message ||
              "Unable to load your profile right now."
          );
        }

        if (bookingsRes.status === "fulfilled") {
          setBookings(bookingsRes.value.data || []);
          setBookingsError("");
        } else if (bookingsRes.reason?.response?.status !== 401) {
          setBookingsError(
            "Unable to load your bookings right now. Make sure BookingService is running on port 8084."
          );
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    loadDashboard();
    return () => {
      active = false;
    };
  }, []);

  const handleStartEdit = () => {
    setEditForm({
      name: profile?.name || "",
      phone: profile?.phone || ""
    });
    setEditError("");
    setSuccess("");
    setIsEditing(true);
  };

  const handleCancelEdit = () => {
    setEditError("");
    setIsEditing(false);
  };

  const handleSaveProfile = async (e) => {
    e.preventDefault();
    setEditError("");
    setSuccess("");

    if (!editForm.name.trim()) {
      setEditError("Full name is required.");
      return;
    }
    if (!/^[0-9+\-\s()]{7,20}$/.test(editForm.phone.trim())) {
      setEditError("Enter a valid phone number (7–20 digits).");
      return;
    }

    setSaving(true);
    try {
      const response = await api.put("/api/users/me", {
        name: editForm.name.trim(),
        phone: editForm.phone.trim()
      });
      setProfile(response.data);
      setIsEditing(false);
      setSuccess("Profile updated successfully.");
      await refreshProfile();
    } catch (err) {
      setEditError(
        err.response?.data?.message ||
          "Could not update profile. Please try again."
      );
    } finally {
      setSaving(false);
    }
  };

  const handleLogout = () => {
    logout();
    navigate("/login", { replace: true });
  };

  if (loading) {
    return (
      <div className="container mt-5 py-5 text-center">
        <div className="spinner-border text-primary" role="status">
          <span className="visually-hidden">Loading dashboard...</span>
        </div>
        <p className="text-muted mt-3">Loading your profile & bookings...</p>
      </div>
    );
  }

  const badgeClass = ROLE_BADGE_CLASSES[profile?.role] || "bg-secondary";
  const memberSince = profile?.createdAt
    ? new Date(profile.createdAt).toLocaleDateString(undefined, {
        year: "numeric",
        month: "long",
        day: "numeric"
      })
    : null;

  const upcomingBookings = bookings.filter(
    (b) => b.status === "CONFIRMED" || b.status === "CHECKED_IN"
  );
  const completedCount = bookings.filter(
    (b) => b.status === "CHECKED_OUT"
  ).length;
  const cancelledCount = bookings.filter(
    (b) => b.status === "CANCELLED"
  ).length;
  const recentBookings = bookings.slice(0, 5);

  return (
    <div className="container mt-4 mb-5 sp-fade-in">
      <div className="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-3">
        <div>
          <Link
            to="/"
            className="btn btn-link text-decoration-none text-secondary ps-0 py-0 d-inline-flex align-items-center gap-1 small mb-1"
          >
            <ArrowLeft size={15} /> Back to Home
          </Link>
          <h2 className="fw-bold mb-0">
            Welcome back, {profile?.name || "Guest"}!
          </h2>
          <p className="text-muted small mb-0">
            Manage your account details, view booking stats, and track upcoming stays.
          </p>
        </div>
        <div className="d-flex flex-wrap gap-2">
          <Link
            to="/hotels"
            className="btn btn-primary btn-sm rounded-pill px-3 d-inline-flex align-items-center gap-1"
          >
            <Hotel size={15} /> Explore Hotels
          </Link>
          <button
            type="button"
            className="btn btn-outline-secondary btn-sm rounded-pill px-3 d-inline-flex align-items-center gap-1"
            onClick={handleLogout}
          >
            <LogOut size={15} /> Logout
          </button>
        </div>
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

      {/* Colorful KPI Stats */}
      <div className="row g-3 mb-4">
        <div className="col-6 col-lg-3">
          <div className="sp-stat-card sp-stat-blue h-100">
            <div className="d-flex justify-content-between align-items-start">
              <div>
                <div className="small opacity-75">Total Bookings</div>
                <div className="display-6 fw-bold mb-0">{bookings.length}</div>
              </div>
              <Calendar size={26} className="opacity-75" />
            </div>
          </div>
        </div>
        <div className="col-6 col-lg-3">
          <div className="sp-stat-card sp-stat-emerald h-100">
            <div className="d-flex justify-content-between align-items-start">
              <div>
                <div className="small opacity-75">Upcoming / Active</div>
                <div className="display-6 fw-bold mb-0">
                  {upcomingBookings.length}
                </div>
              </div>
              <CalendarCheck size={26} className="opacity-75" />
            </div>
          </div>
        </div>
        <div className="col-6 col-lg-3">
          <div className="sp-stat-card sp-stat-indigo h-100">
            <div className="d-flex justify-content-between align-items-start">
              <div>
                <div className="small opacity-75">Completed Stays</div>
                <div className="display-6 fw-bold mb-0">{completedCount}</div>
              </div>
              <CheckCircle2 size={26} className="opacity-75" />
            </div>
          </div>
        </div>
        <div className="col-6 col-lg-3">
          <div className="sp-stat-card sp-stat-rose h-100">
            <div className="d-flex justify-content-between align-items-start">
              <div>
                <div className="small opacity-75">Cancelled</div>
                <div className="display-6 fw-bold mb-0">{cancelledCount}</div>
              </div>
              <XCircle size={26} className="opacity-75" />
            </div>
          </div>
        </div>
      </div>

      <div className="row g-4">
        {/* Profile Card */}
        <div className="col-lg-4">
          <div className="card shadow-sm h-100 overflow-hidden">
            <div className="sp-profile-banner" />
            <div className="card-body px-4 pb-4 pt-0 d-flex flex-column">
              <div
                className="d-flex flex-column align-items-center text-center"
                style={{ marginTop: "-40px" }}
              >
                <div className="sp-avatar-lg mb-2">
                  {getInitials(profile?.name)}
                </div>
                <h4 className="fw-bold mb-1">{profile?.name}</h4>
                <span className={`badge ${badgeClass} rounded-pill px-3 mb-3`}>
                  {profile?.role}
                </span>
              </div>

              {isEditing ? (
                <form onSubmit={handleSaveProfile} className="mt-2">
                  <div className="mb-3">
                    <label
                      htmlFor="edit-name"
                      className="form-label small fw-medium"
                    >
                      Full Name
                    </label>
                    <input
                      id="edit-name"
                      type="text"
                      className="form-control"
                      value={editForm.name}
                      onChange={(e) =>
                        setEditForm((prev) => ({
                          ...prev,
                          name: e.target.value
                        }))
                      }
                      maxLength={100}
                      required
                    />
                  </div>
                  <div className="mb-3">
                    <label
                      htmlFor="edit-phone"
                      className="form-label small fw-medium"
                    >
                      Phone Number
                    </label>
                    <input
                      id="edit-phone"
                      type="tel"
                      className="form-control"
                      value={editForm.phone}
                      onChange={(e) =>
                        setEditForm((prev) => ({
                          ...prev,
                          phone: e.target.value
                        }))
                      }
                      maxLength={20}
                      required
                    />
                  </div>
                  <div className="mb-3">
                    <label className="form-label small text-muted mb-0">
                      Email (read-only)
                    </label>
                    <div className="small text-secondary">{profile?.email}</div>
                  </div>
                  {editError && (
                    <div className="alert alert-danger py-2 small">
                      {editError}
                    </div>
                  )}
                  <div className="d-flex gap-2">
                    <button
                      type="submit"
                      className="btn btn-primary btn-sm rounded-pill px-3 d-inline-flex align-items-center gap-1"
                      disabled={saving}
                    >
                      <Save size={14} /> {saving ? "Saving..." : "Save Changes"}
                    </button>
                    <button
                      type="button"
                      className="btn btn-outline-secondary btn-sm rounded-pill px-3 d-inline-flex align-items-center gap-1"
                      onClick={handleCancelEdit}
                      disabled={saving}
                    >
                      <X size={14} /> Cancel
                    </button>
                  </div>
                </form>
              ) : (
                <>
                  <div className="border-top pt-3 mb-4 d-flex flex-column gap-3 small">
                    <div className="d-flex align-items-center gap-3">
                      <span className="rounded-circle bg-light p-2 text-primary">
                        <User size={16} />
                      </span>
                      <div>
                        <div className="text-muted">Full Name</div>
                        <div className="fw-semibold text-dark">
                          {profile?.name}
                        </div>
                      </div>
                    </div>
                    <div className="d-flex align-items-center gap-3">
                      <span className="rounded-circle bg-light p-2 text-primary">
                        <Mail size={16} />
                      </span>
                      <div className="text-break">
                        <div className="text-muted">Email Address</div>
                        <div className="fw-semibold text-dark">
                          {profile?.email}
                        </div>
                      </div>
                    </div>
                    <div className="d-flex align-items-center gap-3">
                      <span className="rounded-circle bg-light p-2 text-primary">
                        <Phone size={16} />
                      </span>
                      <div>
                        <div className="text-muted">Phone Number</div>
                        <div className="fw-semibold text-dark">
                          {profile?.phone || "Not provided"}
                        </div>
                      </div>
                    </div>
                    {memberSince && (
                      <div className="d-flex align-items-center gap-3">
                        <span className="rounded-circle bg-light p-2 text-primary">
                          <ShieldCheck size={16} />
                        </span>
                        <div>
                          <div className="text-muted">Member Since</div>
                          <div className="fw-semibold text-dark">
                            {memberSince}
                          </div>
                        </div>
                      </div>
                    )}
                  </div>

                  <div className="mt-auto d-grid gap-2">
                    <button
                      type="button"
                      className="btn btn-outline-primary btn-sm rounded-pill d-inline-flex align-items-center justify-content-center gap-1"
                      onClick={handleStartEdit}
                    >
                      <Edit3 size={14} /> Edit Profile
                    </button>

                    {(profile?.role === "MANAGER" ||
                      profile?.role === "ADMIN") && (
                      <Link
                        to="/manager"
                        className="btn btn-outline-warning btn-sm rounded-pill d-inline-flex align-items-center justify-content-center gap-1"
                      >
                        <LayoutDashboard size={14} /> Manager Dashboard
                      </Link>
                    )}

                    {profile?.role === "ADMIN" && (
                      <Link
                        to="/admin"
                        className="btn btn-outline-danger btn-sm rounded-pill d-inline-flex align-items-center justify-content-center gap-1"
                      >
                        <ShieldCheck size={14} /> Admin Dashboard
                      </Link>
                    )}
                  </div>
                </>
              )}
            </div>
          </div>
        </div>

        {/* Upcoming & Recent Bookings */}
        <div className="col-lg-8 d-flex flex-column gap-4">
          {bookingsError && (
            <div className="alert alert-warning small py-2 mb-0">
              {bookingsError}
            </div>
          )}

          {/* Upcoming Stays */}
          <div className="card shadow-sm p-4">
            <div className="d-flex justify-content-between align-items-center mb-3">
              <h4 className="fw-bold mb-0">Upcoming & Active Stays</h4>
              <Link
                to="/my-bookings"
                className="btn btn-outline-primary btn-sm rounded-pill px-3"
              >
                Manage All
              </Link>
            </div>

            {upcomingBookings.length === 0 ? (
              <div className="text-center py-4 rounded-3 bg-light border">
                <p className="text-muted mb-2">
                  No upcoming stays scheduled right now.
                </p>
                <Link
                  to="/hotels"
                  className="btn btn-primary btn-sm rounded-pill px-3"
                >
                  Search Hotels & Book Now
                </Link>
              </div>
            ) : (
              <div className="row g-3">
                {upcomingBookings.slice(0, 2).map((b) => (
                  <div className="col-md-6" key={b.id}>
                    <div className="border rounded-3 p-3 h-100 bg-light d-flex flex-column">
                      <div className="d-flex justify-content-between align-items-start gap-2 mb-1">
                        <h6 className="fw-bold mb-0">{b.hotelName}</h6>
                        <span
                          className={`badge ${
                            STATUS_BADGES[b.status] || "bg-secondary"
                          }`}
                        >
                          {b.status}
                        </span>
                      </div>
                      <div className="small text-muted mb-2">
                        {b.hotelCity} · Room {b.roomNumber} ({b.roomCategory})
                      </div>
                      <div className="small mb-3">
                        <strong>{b.checkInDate}</strong> →{" "}
                        <strong>{b.checkOutDate}</strong> ({b.nights}{" "}
                        {b.nights === 1 ? "night" : "nights"})
                      </div>
                      <div className="mt-auto d-flex justify-content-between align-items-center pt-2 border-top">
                        <span className="fw-bold text-success">
                          ₹{Number(b.totalAmount).toLocaleString()}
                        </span>
                        <Link
                          to={`/booking-confirmation/${b.id}`}
                          className="btn btn-sm btn-primary rounded-pill px-3"
                        >
                          View Details
                        </Link>
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>

          {/* Recent Bookings */}
          <div className="card shadow-sm p-4">
            <div className="d-flex justify-content-between align-items-center mb-3">
              <h4 className="fw-bold mb-0">Recent Bookings</h4>
              <Link
                to="/my-bookings"
                className="small text-decoration-none fw-semibold"
              >
                View Full History →
              </Link>
            </div>

            {recentBookings.length === 0 ? (
              <p className="text-muted small mb-0">
                Your booking history will appear here after your first reservation.
              </p>
            ) : (
              <div className="table-responsive">
                <table className="table table-hover align-middle mb-0 small">
                  <thead className="table-light">
                    <tr>
                      <th>Reference</th>
                      <th>Hotel & Room</th>
                      <th>Dates</th>
                      <th>Amount</th>
                      <th>Status</th>
                      <th className="text-end">Action</th>
                    </tr>
                  </thead>
                  <tbody>
                    {recentBookings.map((b) => (
                      <tr key={b.id}>
                        <td className="fw-semibold">{b.bookingReference}</td>
                        <td>
                          <div className="fw-semibold">{b.hotelName}</div>
                          <div className="text-muted">
                            {b.hotelCity} · Room {b.roomNumber}
                          </div>
                        </td>
                        <td className="text-nowrap">
                          {b.checkInDate} → {b.checkOutDate}
                        </td>
                        <td className="fw-semibold text-success">
                          ₹{Number(b.totalAmount).toLocaleString()}
                        </td>
                        <td>
                          <span
                            className={`badge ${
                              STATUS_BADGES[b.status] || "bg-secondary"
                            }`}
                          >
                            {b.status}
                          </span>
                        </td>
                        <td className="text-end">
                          <Link
                            to={`/booking-confirmation/${b.id}`}
                            className="btn btn-sm btn-outline-primary rounded-pill px-3"
                          >
                            Details
                          </Link>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}

export default Profile;
