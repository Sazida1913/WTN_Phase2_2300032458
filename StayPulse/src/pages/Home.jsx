import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import {
  ArrowRight,
  CalendarCheck,
  MapPin,
  Search,
  ShieldCheck,
  Sparkles,
  User
} from "lucide-react";
import HotelCard from "../components/HotelCard";
import { useAuth } from "../context/useAuth";
import { hotelApi } from "../services/api";
import { SHOWCASE_GALLERY, hotelSeafront } from "../utils/hotelImages";

function Home() {
  const { isAuthenticated, user } = useAuth();
  const navigate = useNavigate();

  const [featuredHotels, setFeaturedHotels] = useState([]);
  const [city, setCity] = useState("");
  const [hotelName, setHotelName] = useState("");
  const [minRating, setMinRating] = useState("");

  useEffect(() => {
    let active = true;
    hotelApi
      .get("/api/hotels")
      .then((res) => {
        if (!active || !Array.isArray(res.data)) return;
        setFeaturedHotels(
          res.data.slice(0, 3).map((h) => ({
            ...h,
            source: "STAYPULSE",
            bookableInternally: true,
            priceAvailable: true
          }))
        );
      })
      .catch(() => {
        // Omit featured API cards cleanly if HotelService is offline.
      });
    return () => {
      active = false;
    };
  }, []);

  const handleHeroSearch = (e) => {
    e.preventDefault();
    const params = new URLSearchParams();
    if (city.trim()) params.set("city", city.trim());
    if (hotelName.trim()) params.set("name", hotelName.trim());
    if (minRating) params.set("minRating", minRating);
    const qs = params.toString();
    navigate(qs ? `/hotels?${qs}` : "/hotels");
  };

  return (
    <div className="sp-fade-in">
      <section
        className="home-hero-section"
        style={{ backgroundImage: `url(${hotelSeafront})` }}
      >
        <div className="home-hero-overlay py-5">
          <div className="container text-white">
            <div className="col-lg-9 col-xl-8">
              <span className="badge bg-white bg-opacity-25 text-white border border-light border-opacity-25 mb-3 px-3 py-2 fw-medium rounded-pill d-inline-flex align-items-center gap-2">
                <Sparkles size={14} />
                {isAuthenticated
                  ? `Welcome back, ${user?.name || "Guest"}`
                  : "Trusted Hotel Booking Platform"}
              </span>

              <h1 className="display-4 fw-bold mb-3">
                {isAuthenticated
                  ? `Ready for your next stay, ${user?.name?.split(" ")[0] || "Guest"}?`
                  : "Find Your Perfect Stay Across India"}
              </h1>

              <p className="lead mb-4 text-light opacity-75">
                {isAuthenticated
                  ? "Search approved hotels, check live room availability, manage your upcoming bookings, and book effortlessly inside StayPulse."
                  : "Browse curated hotels, compare room categories and transparent rates, check live availability by date, and confirm your stay securely."}
              </p>

              <form onSubmit={handleHeroSearch} className="sp-hero-search mb-4 text-dark">
                <div className="row g-2 align-items-end">
                  <div className="col-md-4">
                    <label
                      htmlFor="hero-city"
                      className="form-label small fw-semibold text-secondary mb-1 d-flex align-items-center gap-1"
                    >
                      <MapPin size={14} /> City
                    </label>
                    <input
                      id="hero-city"
                      type="text"
                      className="form-control"
                      placeholder="e.g. Vijayawada, Hyderabad"
                      value={city}
                      onChange={(e) => setCity(e.target.value)}
                    />
                  </div>
                  <div className="col-md-4">
                    <label
                      htmlFor="hero-name"
                      className="form-label small fw-semibold text-secondary mb-1 d-flex align-items-center gap-1"
                    >
                      <Search size={14} /> Hotel Name
                    </label>
                    <input
                      id="hero-name"
                      type="text"
                      className="form-control"
                      placeholder="e.g. Novotel, Taj Krishna"
                      value={hotelName}
                      onChange={(e) => setHotelName(e.target.value)}
                    />
                  </div>
                  <div className="col-md-2">
                    <label
                      htmlFor="hero-rating"
                      className="form-label small fw-semibold text-secondary mb-1"
                    >
                      Rating
                    </label>
                    <select
                      id="hero-rating"
                      className="form-select"
                      value={minRating}
                      onChange={(e) => setMinRating(e.target.value)}
                    >
                      <option value="">Any</option>
                      <option value="3.5">3.5+</option>
                      <option value="4">4.0+</option>
                      <option value="4.5">4.5+</option>
                    </select>
                  </div>
                  <div className="col-md-2 d-grid">
                    <button
                      type="submit"
                      className="btn btn-primary d-inline-flex align-items-center justify-content-center gap-1"
                    >
                      <Search size={16} />
                      Search
                    </button>
                  </div>
                </div>
              </form>

              <div className="d-flex flex-wrap gap-2">
                {isAuthenticated ? (
                  <>
                    <Link
                      to="/hotels"
                      className="btn btn-primary btn-lg px-4 rounded-pill d-inline-flex align-items-center gap-2"
                    >
                      Explore Hotels <ArrowRight size={18} />
                    </Link>
                    <Link
                      to="/my-bookings"
                      className="btn btn-light btn-lg px-4 rounded-pill d-inline-flex align-items-center gap-2 text-primary fw-semibold"
                    >
                      <CalendarCheck size={18} /> View My Bookings
                    </Link>
                    <Link
                      to="/profile"
                      className="btn btn-outline-light btn-lg px-4 rounded-pill d-inline-flex align-items-center gap-2"
                    >
                      <User size={18} /> My Profile
                    </Link>
                  </>
                ) : (
                  <>
                    <Link
                      to="/hotels"
                      className="btn btn-primary btn-lg px-4 rounded-pill d-inline-flex align-items-center gap-2"
                    >
                      Explore Hotels <ArrowRight size={18} />
                    </Link>
                    <Link
                      to="/register"
                      className="btn btn-light btn-lg px-4 rounded-pill text-primary fw-semibold"
                    >
                      Create Account
                    </Link>
                    <Link
                      to="/login"
                      className="btn btn-outline-light btn-lg px-4 rounded-pill"
                    >
                      Login
                    </Link>
                  </>
                )}
              </div>

              <p className="small text-white-50 mt-3 mb-0">
                Hero photography shown for illustrative purposes.
              </p>
            </div>
          </div>
        </div>
      </section>

      <section className="container py-5">
        <div className="d-flex justify-content-between align-items-end flex-wrap gap-2 mb-4">
          <div>
            <h2 className="fw-bold mb-1">Experience Comfort & Style</h2>
            <p className="text-muted mb-0">
              Preview typical hotel exteriors, welcoming lobbies, and spacious suites
            </p>
          </div>
          <Link
            to="/hotels"
            className="btn btn-outline-primary btn-sm rounded-pill px-3"
          >
            Browse All Hotels →
          </Link>
        </div>

        <div className="row g-4">
          {SHOWCASE_GALLERY.map((item) => (
            <div className="col-md-4" key={item.title}>
              <div className="card hotel-card h-100">
                <div className="hotel-card-media">
                  <img
                    src={item.src}
                    alt={item.title}
                    className="hotel-card-img"
                    loading="lazy"
                  />
                  <span className="hotel-image-caption">Illustrative image</span>
                </div>
                <div className="card-body">
                  <h5 className="card-title fw-semibold mb-1">{item.title}</h5>
                  <p className="text-muted small mb-0">{item.caption}</p>
                </div>
              </div>
            </div>
          ))}
        </div>
      </section>

      {featuredHotels.length > 0 && (
        <section className="container pb-5">
          <div className="d-flex justify-content-between align-items-end flex-wrap gap-2 mb-4">
            <div>
              <h2 className="fw-bold mb-1">Featured Hotels</h2>
              <p className="text-muted mb-0">
                Approved StayPulse properties ready for instant in-app booking
              </p>
            </div>
            <Link
              to="/hotels"
              className="btn btn-primary btn-sm rounded-pill px-3"
            >
              View All Hotels
            </Link>
          </div>
          <div className="row">
            {featuredHotels.map((hotel) => (
              <HotelCard key={hotel.id} hotel={hotel} />
            ))}
          </div>
        </section>
      )}

      <section className="bg-white py-5 border-top">
        <div className="container">
          <div className="text-center mb-4">
            <h2 className="fw-bold mb-1">Why Choose StayPulse?</h2>
            <p className="text-muted mb-0">
              Built for smooth, reliable, and transparent hotel bookings
            </p>
          </div>
          <div className="row text-center g-4">
            <div className="col-md-4">
              <div className="card hotel-card p-4 h-100">
                <div className="sp-feature-icon bg-primary bg-opacity-10 text-primary">
                  <MapPin size={24} />
                </div>
                <h5 className="fw-semibold">Curated Hotels</h5>
                <p className="text-muted mb-0 small">
                  Explore approved city, boutique, and luxury properties across major destinations.
                </p>
              </div>
            </div>
            <div className="col-md-4">
              <div className="card hotel-card p-4 h-100">
                <div className="sp-feature-icon bg-success bg-opacity-10 text-success">
                  <CalendarCheck size={24} />
                </div>
                <h5 className="fw-semibold">Live Availability</h5>
                <p className="text-muted mb-0 small">
                  Check room availability by exact dates and prevent double bookings automatically.
                </p>
              </div>
            </div>
            <div className="col-md-4">
              <div className="card hotel-card p-4 h-100">
                <div className="sp-feature-icon bg-warning bg-opacity-10 text-warning">
                  <ShieldCheck size={24} />
                </div>
                <h5 className="fw-semibold">Secure Accounts</h5>
                <p className="text-muted mb-0 small">
                  JWT-protected bookings, server-verified pricing, and easy reservation management.
                </p>
              </div>
            </div>
          </div>
        </div>
      </section>
    </div>
  );
}

export default Home;
