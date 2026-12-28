import { useEffect, useState } from "react";
import { authApi, bookingApi, hotelApi } from "../services/api";

const APPROVAL_BADGES = {
  APPROVED: "bg-success",
  PENDING: "bg-warning text-dark",
  REJECTED: "bg-danger"
};

const BOOKING_BADGES = {
  CONFIRMED: "bg-success",
  CHECKED_IN: "bg-primary",
  CHECKED_OUT: "bg-secondary",
  CANCELLED: "bg-danger"
};

function AdminDashboard() {
  const [activeTab, setActiveTab] = useState("hotels");
  const [hotels, setHotels] = useState([]);
  const [users, setUsers] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  useEffect(() => {
    let active = true;
    Promise.all([
      hotelApi.get("/api/admin/hotels"),
      authApi.get("/api/admin/users"),
      bookingApi.get("/api/admin/bookings")
    ])
      .then(([hRes, uRes, bRes]) => {
        if (!active) return;
        setHotels(hRes.data);
        setUsers(uRes.data);
        setBookings(bRes.data);
      })
      .catch((err) => {
        if (active && err.response?.status !== 401) {
          setError(
            err.response?.data?.message ||
              "Unable to load admin data. Ensure Auth, Hotel, and Booking services are running."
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

  const handleApproval = async (hotelId, status) => {
    setError("");
    setSuccess("");
    const rejectionReason =
      status === "REJECTED"
        ? window.prompt("Optional rejection reason:", "Needs verification")
        : null;
    if (status === "REJECTED" && rejectionReason === null) {
      return;
    }

    try {
      await hotelApi.patch(`/api/admin/hotels/${hotelId}/approval`, {
        status,
        rejectionReason
      });
      setSuccess(`Hotel ${status.toLowerCase()}.`);
      const hRes = await hotelApi.get("/api/admin/hotels");
      setHotels(hRes.data);
    } catch (err) {
      setError(err.response?.data?.message || "Failed to update hotel status.");
    }
  };

  const handleRoleChange = async (userId, role) => {
    setError("");
    setSuccess("");
    try {
      const res = await authApi.patch(`/api/admin/users/${userId}/role`, {
        role
      });
      setUsers((prev) =>
        prev.map((u) => (u.id === userId ? res.data : u))
      );
      setSuccess(`Updated user role to ${role}.`);
    } catch (err) {
      setError(err.response?.data?.message || "Failed to update role.");
    }
  };

  return (
    <div className="container mt-4 mb-5">
      <h2 className="mb-3">Admin Dashboard</h2>

      <ul className="nav nav-tabs mb-4">
        <li className="nav-item">
          <button
            type="button"
            className={`nav-link ${activeTab === "hotels" ? "active" : ""}`}
            onClick={() => setActiveTab("hotels")}
          >
            Hotel Approvals ({hotels.length})
          </button>
        </li>
        <li className="nav-item">
          <button
            type="button"
            className={`nav-link ${activeTab === "users" ? "active" : ""}`}
            onClick={() => setActiveTab("users")}
          >
            Manage Users ({users.length})
          </button>
        </li>
        <li className="nav-item">
          <button
            type="button"
            className={`nav-link ${activeTab === "bookings" ? "active" : ""}`}
            onClick={() => setActiveTab("bookings")}
          >
            Monitor Bookings ({bookings.length})
          </button>
        </li>
      </ul>

      {error && <div className="alert alert-danger">{error}</div>}
      {success && <div className="alert alert-success">{success}</div>}

      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" role="status" />
        </div>
      ) : activeTab === "hotels" ? (
        <div className="table-responsive card shadow-sm">
          {hotels.length === 0 ? (
            <div className="p-4 text-center text-muted">
              No hotels registered yet.
            </div>
          ) : (
            <table className="table table-hover mb-0 align-middle">
              <thead className="table-light">
                <tr>
                  <th>Hotel</th>
                  <th>City</th>
                  <th>Manager</th>
                  <th>Price</th>
                  <th>Status</th>
                  <th className="text-end">Actions</th>
                </tr>
              </thead>
              <tbody>
                {hotels.map((hotel) => (
                  <tr key={hotel.id}>
                    <td className="fw-semibold">{hotel.name}</td>
                    <td>{hotel.city}</td>
                    <td className="small">{hotel.managerEmail}</td>
                    <td>₹{Number(hotel.startingPrice).toLocaleString()}</td>
                    <td>
                      <span
                        className={`badge ${APPROVAL_BADGES[hotel.approvalStatus] || "bg-secondary"}`}
                      >
                        {hotel.approvalStatus}
                      </span>
                    </td>
                    <td className="text-end">
                      <div className="btn-group btn-group-sm">
                        {hotel.approvalStatus !== "APPROVED" && (
                          <button
                            type="button"
                            className="btn btn-outline-success"
                            onClick={() => handleApproval(hotel.id, "APPROVED")}
                          >
                            Approve
                          </button>
                        )}
                        {hotel.approvalStatus !== "REJECTED" && (
                          <button
                            type="button"
                            className="btn btn-outline-danger"
                            onClick={() => handleApproval(hotel.id, "REJECTED")}
                          >
                            Reject
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      ) : activeTab === "users" ? (
        <div className="table-responsive card shadow-sm">
          <table className="table table-hover mb-0 align-middle">
            <thead className="table-light">
              <tr>
                <th>ID</th>
                <th>Name</th>
                <th>Email</th>
                <th>Phone</th>
                <th>Role</th>
              </tr>
            </thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.id}>
                  <td>{u.id}</td>
                  <td className="fw-semibold">{u.name}</td>
                  <td>{u.email}</td>
                  <td>{u.phone || "—"}</td>
                  <td style={{ maxWidth: "180px" }}>
                    <select
                      className="form-select form-select-sm"
                      value={u.role}
                      onChange={(e) => handleRoleChange(u.id, e.target.value)}
                    >
                      <option value="CUSTOMER">CUSTOMER</option>
                      <option value="MANAGER">MANAGER</option>
                      <option value="ADMIN">ADMIN</option>
                    </select>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <div className="table-responsive card shadow-sm">
          {bookings.length === 0 ? (
            <div className="p-4 text-center text-muted">
              No bookings recorded yet.
            </div>
          ) : (
            <table className="table table-hover mb-0 align-middle">
              <thead className="table-light">
                <tr>
                  <th>Ref</th>
                  <th>Customer</th>
                  <th>Hotel / Room</th>
                  <th>Dates</th>
                  <th>Total</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {bookings.map((b) => (
                  <tr key={b.id}>
                    <td className="fw-semibold">{b.bookingReference}</td>
                    <td className="small">{b.customerEmail}</td>
                    <td>
                      {b.hotelName}
                      <div className="small text-muted">
                        Room {b.roomNumber} ({b.roomCategory})
                      </div>
                    </td>
                    <td className="small">
                      {b.checkInDate} → {b.checkOutDate}
                    </td>
                    <td>₹{Number(b.totalAmount).toLocaleString()}</td>
                    <td>
                      <span
                        className={`badge ${BOOKING_BADGES[b.status] || "bg-secondary"}`}
                      >
                        {b.status}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}
    </div>
  );
}

export default AdminDashboard;
