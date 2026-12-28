import { useCallback, useEffect, useState } from "react";
import { bookingApi, hotelApi, roomApi } from "../services/api";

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

const EMPTY_HOTEL = {
  name: "",
  description: "",
  city: "",
  address: "",
  state: "",
  country: "India",
  amenities: "",
  rating: "4.0",
  startingPrice: "",
  imageUrl: ""
};

const EMPTY_ROOM = {
  roomNumber: "",
  category: "STANDARD",
  description: "",
  pricePerNight: "",
  capacity: "2",
  amenities: "",
  active: true
};

function ManagerDashboard() {
  const [activeTab, setActiveTab] = useState("hotels");
  const [hotels, setHotels] = useState([]);
  const [selectedHotelId, setSelectedHotelId] = useState("");
  const [rooms, setRooms] = useState([]);
  const [bookings, setBookings] = useState([]);

  const [hotelForm, setHotelForm] = useState(EMPTY_HOTEL);
  const [editingHotelId, setEditingHotelId] = useState(null);

  const [roomForm, setRoomForm] = useState(EMPTY_ROOM);
  const [editingRoomId, setEditingRoomId] = useState(null);

  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  const [loading, setLoading] = useState(true);

  const loadHotels = useCallback(async () => {
    const res = await hotelApi.get("/api/hotels/my");
    setHotels(res.data);
    setSelectedHotelId((current) => {
      if (current && res.data.some((h) => String(h.id) === String(current))) {
        return current;
      }
      return res.data.length > 0 ? String(res.data[0].id) : "";
    });
  }, []);

  const loadRooms = useCallback(async (hotelId) => {
    if (!hotelId) {
      setRooms([]);
      return;
    }
    const res = await roomApi.get(`/api/rooms/hotel/${hotelId}`, {
      params: { includeInactive: true }
    });
    setRooms(res.data);
  }, []);

  const loadBookings = useCallback(async () => {
    const res = await bookingApi.get("/api/bookings/manager");
    setBookings(res.data);
  }, []);

  useEffect(() => {
    let active = true;
    async function init() {
      setLoading(true);
      setError("");
      try {
        await Promise.all([loadHotels(), loadBookings()]);
      } catch (err) {
        if (active && err.response?.status !== 401) {
          setError(
            err.response?.data?.message ||
              "Unable to load manager data. Ensure HotelService and BookingService are running."
          );
        }
      } finally {
        if (active) setLoading(false);
      }
    }
    init();
    return () => {
      active = false;
    };
  }, [loadHotels, loadBookings]);

  useEffect(() => {
    if (!selectedHotelId) {
      return undefined;
    }
    let active = true;
    roomApi
      .get(`/api/rooms/hotel/${selectedHotelId}`, {
        params: { includeInactive: true }
      })
      .then((res) => {
        if (active) setRooms(res.data);
      })
      .catch((err) => {
        if (active && err.response?.status !== 401) {
          setError(err.response?.data?.message || "Unable to load rooms.");
        }
      });
    return () => {
      active = false;
    };
  }, [selectedHotelId]);

  const handleHotelSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setSuccess("");
    try {
      const payload = {
        ...hotelForm,
        rating: hotelForm.rating ? Number(hotelForm.rating) : 4.0,
        startingPrice: Number(hotelForm.startingPrice)
      };
      if (editingHotelId) {
        await hotelApi.put(`/api/hotels/${editingHotelId}`, payload);
        setSuccess("Hotel updated successfully.");
      } else {
        await hotelApi.post("/api/hotels", payload);
        setSuccess("Hotel registered! It will appear publicly after admin approval.");
      }
      setHotelForm(EMPTY_HOTEL);
      setEditingHotelId(null);
      await loadHotels();
    } catch (err) {
      setError(err.response?.data?.message || "Failed to save hotel.");
    }
  };

  const handleEditHotel = (hotel) => {
    setEditingHotelId(hotel.id);
    setHotelForm({
      name: hotel.name || "",
      description: hotel.description || "",
      city: hotel.city || "",
      address: hotel.address || "",
      state: hotel.state || "",
      country: hotel.country || "India",
      amenities: hotel.amenities || "",
      rating: String(hotel.rating ?? "4.0"),
      startingPrice: String(hotel.startingPrice ?? ""),
      imageUrl: hotel.imageUrl || ""
    });
  };

  const handleDeleteHotel = async (hotelId) => {
    setError("");
    setSuccess("");
    try {
      await hotelApi.delete(`/api/hotels/${hotelId}`);
      setSuccess("Hotel deleted.");
      await loadHotels();
    } catch (err) {
      setError(err.response?.data?.message || "Failed to delete hotel.");
    }
  };

  const handleRoomSubmit = async (e) => {
    e.preventDefault();
    if (!selectedHotelId) {
      setError("Register and select a hotel first.");
      return;
    }
    setError("");
    setSuccess("");
    try {
      const payload = {
        ...roomForm,
        hotelId: Number(selectedHotelId),
        pricePerNight: Number(roomForm.pricePerNight),
        capacity: Number(roomForm.capacity)
      };
      if (editingRoomId) {
        await roomApi.put(`/api/rooms/${editingRoomId}`, payload);
        setSuccess("Room updated.");
      } else {
        await roomApi.post("/api/rooms", payload);
        setSuccess("Room added.");
      }
      setRoomForm(EMPTY_ROOM);
      setEditingRoomId(null);
      await loadRooms(selectedHotelId);
    } catch (err) {
      setError(err.response?.data?.message || "Failed to save room.");
    }
  };

  const handleEditRoom = (room) => {
    setEditingRoomId(room.id);
    setRoomForm({
      roomNumber: room.roomNumber || "",
      category: room.category || "STANDARD",
      description: room.description || "",
      pricePerNight: String(room.pricePerNight ?? ""),
      capacity: String(room.capacity ?? "2"),
      amenities: room.amenities || "",
      active: Boolean(room.active)
    });
  };

  const handleToggleRoom = async (room) => {
    setError("");
    setSuccess("");
    try {
      await roomApi.patch(`/api/rooms/${room.id}/availability`, {
        active: !room.active
      });
      await loadRooms(selectedHotelId);
    } catch (err) {
      setError(err.response?.data?.message || "Failed to update availability.");
    }
  };

  const handleDeleteRoom = async (roomId) => {
    setError("");
    setSuccess("");
    try {
      await roomApi.delete(`/api/rooms/${roomId}`);
      setSuccess("Room deleted.");
      await loadRooms(selectedHotelId);
    } catch (err) {
      setError(err.response?.data?.message || "Failed to delete room.");
    }
  };

  const handleBookingAction = async (id, action) => {
    setError("");
    setSuccess("");
    try {
      await bookingApi.patch(`/api/bookings/${id}/${action}`);
      setSuccess(`Booking ${action.replace("-", " ")} completed.`);
      await loadBookings();
    } catch (err) {
      setError(err.response?.data?.message || "Failed to update reservation.");
    }
  };

  return (
    <div className="container mt-4 mb-5">
      <h2 className="mb-3">Hotel Manager Dashboard</h2>

      <ul className="nav nav-tabs mb-4">
        <li className="nav-item">
          <button
            type="button"
            className={`nav-link ${activeTab === "hotels" ? "active" : ""}`}
            onClick={() => setActiveTab("hotels")}
          >
            My Hotels ({hotels.length})
          </button>
        </li>
        <li className="nav-item">
          <button
            type="button"
            className={`nav-link ${activeTab === "rooms" ? "active" : ""}`}
            onClick={() => setActiveTab("rooms")}
          >
            Manage Rooms
          </button>
        </li>
        <li className="nav-item">
          <button
            type="button"
            className={`nav-link ${activeTab === "reservations" ? "active" : ""}`}
            onClick={() => setActiveTab("reservations")}
          >
            Reservations ({bookings.length})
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
        <div className="row g-4">
          <div className="col-lg-5">
            <div className="card shadow-sm p-3">
              <h5 className="mb-3">
                {editingHotelId ? "Edit Hotel" : "Register New Hotel"}
              </h5>
              <form onSubmit={handleHotelSubmit}>
                <div className="mb-2">
                  <label className="form-label small">Hotel Name</label>
                  <input
                    className="form-control form-control-sm"
                    value={hotelForm.name}
                    onChange={(e) =>
                      setHotelForm({ ...hotelForm, name: e.target.value })
                    }
                    required
                  />
                </div>
                <div className="row g-2 mb-2">
                  <div className="col-6">
                    <label className="form-label small">City</label>
                    <input
                      className="form-control form-control-sm"
                      value={hotelForm.city}
                      onChange={(e) =>
                        setHotelForm({ ...hotelForm, city: e.target.value })
                      }
                      required
                    />
                  </div>
                  <div className="col-6">
                    <label className="form-label small">State</label>
                    <input
                      className="form-control form-control-sm"
                      value={hotelForm.state}
                      onChange={(e) =>
                        setHotelForm({ ...hotelForm, state: e.target.value })
                      }
                    />
                  </div>
                </div>
                <div className="mb-2">
                  <label className="form-label small">Address</label>
                  <input
                    className="form-control form-control-sm"
                    value={hotelForm.address}
                    onChange={(e) =>
                      setHotelForm({ ...hotelForm, address: e.target.value })
                    }
                    required
                  />
                </div>
                <div className="row g-2 mb-2">
                  <div className="col-6">
                    <label className="form-label small">Starting Price (₹)</label>
                    <input
                      type="number"
                      min="1"
                      className="form-control form-control-sm"
                      value={hotelForm.startingPrice}
                      onChange={(e) =>
                        setHotelForm({
                          ...hotelForm,
                          startingPrice: e.target.value
                        })
                      }
                      required
                    />
                  </div>
                  <div className="col-6">
                    <label className="form-label small">Rating (0–5)</label>
                    <input
                      type="number"
                      step="0.1"
                      min="0"
                      max="5"
                      className="form-control form-control-sm"
                      value={hotelForm.rating}
                      onChange={(e) =>
                        setHotelForm({ ...hotelForm, rating: e.target.value })
                      }
                    />
                  </div>
                </div>
                <div className="mb-2">
                  <label className="form-label small">
                    Amenities (comma-separated)
                  </label>
                  <input
                    className="form-control form-control-sm"
                    placeholder="WiFi, Pool, Parking"
                    value={hotelForm.amenities}
                    onChange={(e) =>
                      setHotelForm({ ...hotelForm, amenities: e.target.value })
                    }
                  />
                </div>
                <div className="mb-2">
                  <label className="form-label small">Description</label>
                  <textarea
                    rows={2}
                    className="form-control form-control-sm"
                    value={hotelForm.description}
                    onChange={(e) =>
                      setHotelForm({
                        ...hotelForm,
                        description: e.target.value
                      })
                    }
                  />
                </div>
                <div className="d-flex gap-2">
                  <button type="submit" className="btn btn-primary btn-sm">
                    {editingHotelId ? "Update Hotel" : "Register Hotel"}
                  </button>
                  {editingHotelId && (
                    <button
                      type="button"
                      className="btn btn-outline-secondary btn-sm"
                      onClick={() => {
                        setEditingHotelId(null);
                        setHotelForm(EMPTY_HOTEL);
                      }}
                    >
                      Cancel
                    </button>
                  )}
                </div>
              </form>
            </div>
          </div>

          <div className="col-lg-7">
            {hotels.length === 0 ? (
              <div className="card shadow-sm p-4 text-center text-muted">
                No hotels registered yet. Use the form to add your first hotel.
              </div>
            ) : (
              <div className="d-flex flex-column gap-3">
                {hotels.map((hotel) => (
                  <div key={hotel.id} className="card shadow-sm p-3">
                    <div className="d-flex justify-content-between align-items-start gap-2 mb-1">
                      <div>
                        <h5 className="mb-0">{hotel.name}</h5>
                        <div className="small text-muted">
                          {hotel.city} · ₹{Number(hotel.startingPrice).toLocaleString()} / night · ★ {Number(hotel.rating).toFixed(1)}
                        </div>
                      </div>
                      <span
                        className={`badge ${APPROVAL_BADGES[hotel.approvalStatus] || "bg-secondary"}`}
                      >
                        {hotel.approvalStatus}
                      </span>
                    </div>
                    {hotel.rejectionReason && (
                      <div className="small text-danger mb-2">
                        Reason: {hotel.rejectionReason}
                      </div>
                    )}
                    <div className="d-flex gap-2 mt-2">
                      <button
                        type="button"
                        className="btn btn-outline-primary btn-sm"
                        onClick={() => handleEditHotel(hotel)}
                      >
                        Edit
                      </button>
                      <button
                        type="button"
                        className="btn btn-outline-success btn-sm"
                        onClick={() => {
                          setSelectedHotelId(String(hotel.id));
                          setActiveTab("rooms");
                        }}
                      >
                        Manage Rooms
                      </button>
                      <button
                        type="button"
                        className="btn btn-outline-danger btn-sm ms-auto"
                        onClick={() => handleDeleteHotel(hotel.id)}
                      >
                        Delete
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      ) : activeTab === "rooms" ? (
        <div className="row g-4">
          <div className="col-12">
            <label className="form-label fw-semibold" htmlFor="select-hotel">
              Select Hotel
            </label>
            <select
              id="select-hotel"
              className="form-select"
              value={selectedHotelId}
              onChange={(e) => setSelectedHotelId(e.target.value)}
            >
              <option value="">-- Choose a hotel --</option>
              {hotels.map((h) => (
                <option key={h.id} value={h.id}>
                  {h.name} ({h.city}) — {h.approvalStatus}
                </option>
              ))}
            </select>
          </div>

          <div className="col-lg-4">
            <div className="card shadow-sm p-3">
              <h5 className="mb-3">
                {editingRoomId ? "Edit Room" : "Add Room"}
              </h5>
              <form onSubmit={handleRoomSubmit}>
                <div className="mb-2">
                  <label className="form-label small">Room Number</label>
                  <input
                    className="form-control form-control-sm"
                    value={roomForm.roomNumber}
                    onChange={(e) =>
                      setRoomForm({ ...roomForm, roomNumber: e.target.value })
                    }
                    required
                  />
                </div>
                <div className="mb-2">
                  <label className="form-label small">Category</label>
                  <select
                    className="form-select form-select-sm"
                    value={roomForm.category}
                    onChange={(e) =>
                      setRoomForm({ ...roomForm, category: e.target.value })
                    }
                  >
                    <option value="STANDARD">STANDARD</option>
                    <option value="DELUXE">DELUXE</option>
                    <option value="EXECUTIVE">EXECUTIVE</option>
                    <option value="SUITE">SUITE</option>
                    <option value="FAMILY">FAMILY</option>
                  </select>
                </div>
                <div className="row g-2 mb-2">
                  <div className="col-6">
                    <label className="form-label small">Price / Night (₹)</label>
                    <input
                      type="number"
                      min="1"
                      className="form-control form-control-sm"
                      value={roomForm.pricePerNight}
                      onChange={(e) =>
                        setRoomForm({
                          ...roomForm,
                          pricePerNight: e.target.value
                        })
                      }
                      required
                    />
                  </div>
                  <div className="col-6">
                    <label className="form-label small">Capacity</label>
                    <input
                      type="number"
                      min="1"
                      max="20"
                      className="form-control form-control-sm"
                      value={roomForm.capacity}
                      onChange={(e) =>
                        setRoomForm({ ...roomForm, capacity: e.target.value })
                      }
                      required
                    />
                  </div>
                </div>
                <div className="mb-2">
                  <label className="form-label small">Amenities</label>
                  <input
                    className="form-control form-control-sm"
                    value={roomForm.amenities}
                    onChange={(e) =>
                      setRoomForm({ ...roomForm, amenities: e.target.value })
                    }
                  />
                </div>
                <div className="form-check mb-3">
                  <input
                    id="room-active"
                    type="checkbox"
                    className="form-check-input"
                    checked={roomForm.active}
                    onChange={(e) =>
                      setRoomForm({ ...roomForm, active: e.target.checked })
                    }
                  />
                  <label className="form-check-label small" htmlFor="room-active">
                    Available for booking
                  </label>
                </div>
                <div className="d-flex gap-2">
                  <button
                    type="submit"
                    className="btn btn-primary btn-sm"
                    disabled={!selectedHotelId}
                  >
                    {editingRoomId ? "Update Room" : "Add Room"}
                  </button>
                  {editingRoomId && (
                    <button
                      type="button"
                      className="btn btn-outline-secondary btn-sm"
                      onClick={() => {
                        setEditingRoomId(null);
                        setRoomForm(EMPTY_ROOM);
                      }}
                    >
                      Cancel
                    </button>
                  )}
                </div>
              </form>
            </div>
          </div>

          <div className="col-lg-8">
            {rooms.length === 0 ? (
              <div className="card shadow-sm p-4 text-center text-muted">
                No rooms configured for the selected hotel.
              </div>
            ) : (
              <div className="table-responsive card shadow-sm">
                <table className="table table-hover mb-0 align-middle">
                  <thead className="table-light">
                    <tr>
                      <th>Room</th>
                      <th>Category</th>
                      <th>Price</th>
                      <th>Capacity</th>
                      <th>Status</th>
                      <th className="text-end">Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {rooms.map((room) => (
                      <tr key={room.id}>
                        <td className="fw-semibold">{room.roomNumber}</td>
                        <td>{room.category}</td>
                        <td>₹{Number(room.pricePerNight).toLocaleString()}</td>
                        <td>{room.capacity}</td>
                        <td>
                          <span
                            className={`badge ${room.active ? "bg-success" : "bg-secondary"}`}
                          >
                            {room.active ? "Available" : "Unavailable"}
                          </span>
                        </td>
                        <td className="text-end">
                          <div className="btn-group btn-group-sm">
                            <button
                              type="button"
                              className="btn btn-outline-primary"
                              onClick={() => handleEditRoom(room)}
                            >
                              Edit
                            </button>
                            <button
                              type="button"
                              className="btn btn-outline-warning"
                              onClick={() => handleToggleRoom(room)}
                            >
                              {room.active ? "Disable" : "Enable"}
                            </button>
                            <button
                              type="button"
                              className="btn btn-outline-danger"
                              onClick={() => handleDeleteRoom(room.id)}
                            >
                              Delete
                            </button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      ) : (
        <div className="table-responsive card shadow-sm">
          {bookings.length === 0 ? (
            <div className="p-4 text-center text-muted">
              No reservations for your hotels yet.
            </div>
          ) : (
            <table className="table table-hover mb-0 align-middle">
              <thead className="table-light">
                <tr>
                  <th>Ref</th>
                  <th>Hotel / Room</th>
                  <th>Guest</th>
                  <th>Dates</th>
                  <th>Total</th>
                  <th>Status</th>
                  <th className="text-end">Actions</th>
                </tr>
              </thead>
              <tbody>
                {bookings.map((b) => (
                  <tr key={b.id}>
                    <td className="fw-semibold">{b.bookingReference}</td>
                    <td>
                      {b.hotelName}
                      <div className="small text-muted">
                        Room {b.roomNumber} ({b.roomCategory})
                      </div>
                    </td>
                    <td className="small">{b.customerEmail}</td>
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
                    <td className="text-end">
                      <div className="btn-group btn-group-sm">
                        {b.status === "CONFIRMED" && (
                          <>
                            <button
                              type="button"
                              className="btn btn-outline-primary"
                              onClick={() =>
                                handleBookingAction(b.id, "check-in")
                              }
                            >
                              Check In
                            </button>
                            <button
                              type="button"
                              className="btn btn-outline-danger"
                              onClick={() =>
                                handleBookingAction(b.id, "cancel")
                              }
                            >
                              Cancel
                            </button>
                          </>
                        )}
                        {b.status === "CHECKED_IN" && (
                          <button
                            type="button"
                            className="btn btn-outline-secondary"
                            onClick={() =>
                              handleBookingAction(b.id, "check-out")
                            }
                          >
                            Check Out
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
      )}
    </div>
  );
}

export default ManagerDashboard;
