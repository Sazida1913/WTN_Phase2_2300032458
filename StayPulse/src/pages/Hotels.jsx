import { useCallback, useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { ArrowLeft, Search } from "lucide-react";
import { hotelApi } from "../services/api";
import HotelCard from "../components/HotelCard";

function Hotels() {
  const [searchParams] = useSearchParams();
  const [hotels, setHotels] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [providersUsed, setProvidersUsed] = useState([]);
  const [hiddenByPrice, setHiddenByPrice] = useState(0);
  const [hiddenByRating, setHiddenByRating] = useState(0);

  const [filters, setFilters] = useState(() => ({
    city: searchParams.get("city") || "",
    name: searchParams.get("name") || "",
    minPrice: searchParams.get("minPrice") || "",
    maxPrice: searchParams.get("maxPrice") || "",
    minRating: searchParams.get("minRating") || ""
  }));

  const applySearchResponse = (data) => {
    if (Array.isArray(data)) {
      setHotels(data);
      setNotice("");
      setProvidersUsed(["STAYPULSE"]);
      setHiddenByPrice(0);
      setHiddenByRating(0);
      return;
    }
    setHotels(data.results || []);
    setNotice(data.notice || "");
    setProvidersUsed(data.providersUsed || []);
    setHiddenByPrice(data.hiddenByPriceFilterCount || 0);
    setHiddenByRating(data.hiddenByRatingFilterCount || 0);
  };

  const fetchHotels = useCallback(async (activeFilters, includeUnrated = false) => {
    setError("");
    if (
      activeFilters.minPrice &&
      activeFilters.maxPrice &&
      Number(activeFilters.minPrice) > Number(activeFilters.maxPrice)
    ) {
      setError("Minimum price cannot exceed maximum price.");
      return;
    }

    setLoading(true);
    try {
      const params = { includeExternal: true, includeUnrated };
      if (activeFilters.city.trim()) params.city = activeFilters.city.trim();
      if (activeFilters.name.trim()) params.name = activeFilters.name.trim();
      if (activeFilters.minPrice) params.minPrice = activeFilters.minPrice;
      if (activeFilters.maxPrice) params.maxPrice = activeFilters.maxPrice;
      if (activeFilters.minRating) params.minRating = activeFilters.minRating;

      const response = await hotelApi.get("/api/hotels/search", { params });
      applySearchResponse(response.data);
    } catch (err) {
      const msg = err.response?.data?.message;
      setError(
        msg ||
          "HotelService is currently unreachable on port 8082. Start the backend services and click Retry."
      );
      setHotels([]);
      setNotice("");
      setProvidersUsed([]);
      setHiddenByPrice(0);
      setHiddenByRating(0);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    let active = true;
    const params = { includeExternal: true };
    const cityParam = searchParams.get("city")?.trim();
    const nameParam = searchParams.get("name")?.trim();
    const minPriceParam = searchParams.get("minPrice");
    const maxPriceParam = searchParams.get("maxPrice");
    const minRatingParam = searchParams.get("minRating");
    if (cityParam) params.city = cityParam;
    if (nameParam) params.name = nameParam;
    if (minPriceParam) params.minPrice = minPriceParam;
    if (maxPriceParam) params.maxPrice = maxPriceParam;
    if (minRatingParam) params.minRating = minRatingParam;

    hotelApi
      .get("/api/hotels/search", { params })
      .then((response) => {
        if (active) applySearchResponse(response.data);
      })
      .catch((err) => {
        if (active) {
          setError(
            err.response?.data?.message ||
              "HotelService is currently unreachable on port 8082. Start the backend services and click Retry."
          );
          setHotels([]);
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [searchParams]);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFilters((prev) => ({ ...prev, [name]: value }));
  };

  const handleSearch = (e) => {
    e.preventDefault();
    fetchHotels(filters, false);
  };

  const handleReset = () => {
    const cleared = {
      city: "",
      name: "",
      minPrice: "",
      maxPrice: "",
      minRating: ""
    };
    setFilters(cleared);
    fetchHotels(cleared, false);
  };

  const hiddenTotal = hiddenByPrice + hiddenByRating;

  return (
    <div className="container mt-4 mb-5 sp-fade-in">
      <div className="d-flex justify-content-between align-items-center mb-4 flex-wrap gap-2">
        <div>
          <Link
            to="/"
            className="btn btn-link text-decoration-none text-secondary ps-0 py-0 d-inline-flex align-items-center gap-1 small mb-1"
          >
            <ArrowLeft size={15} /> Back to Home
          </Link>
          <h2 className="fw-bold mb-1">Explore Hotels</h2>
          <p className="text-muted mb-0">
            Search hotels by city, name, price, and rating — book rooms directly inside StayPulse
          </p>
        </div>
        <div className="d-flex align-items-center gap-2">
          {providersUsed.map((provider) => (
            <span key={provider} className="badge bg-light text-dark border">
              {provider}
            </span>
          ))}
          <span className="badge bg-secondary fs-6">
            {hotels.length} {hotels.length === 1 ? "Hotel" : "Hotels"}
          </span>
        </div>
      </div>

      <form onSubmit={handleSearch} className="card shadow-sm p-3 mb-4">
        <div className="row g-3 align-items-end">
          <div className="col-md-3">
            <label className="form-label small text-muted" htmlFor="filter-city">
              City
            </label>
            <input
              id="filter-city"
              type="text"
              name="city"
              className="form-control"
              placeholder="e.g. Vijayawada"
              value={filters.city}
              onChange={handleChange}
            />
          </div>

          <div className="col-md-3">
            <label className="form-label small text-muted" htmlFor="filter-name">
              Hotel Name
            </label>
            <input
              id="filter-name"
              type="text"
              name="name"
              className="form-control"
              placeholder="e.g. Novotel"
              value={filters.name}
              onChange={handleChange}
            />
          </div>

          <div className="col-md-2">
            <label className="form-label small text-muted" htmlFor="filter-min-price">
              Min Price (₹)
            </label>
            <input
              id="filter-min-price"
              type="number"
              min="0"
              name="minPrice"
              className="form-control"
              placeholder="0"
              value={filters.minPrice}
              onChange={handleChange}
            />
          </div>

          <div className="col-md-2">
            <label className="form-label small text-muted" htmlFor="filter-max-price">
              Max Price (₹)
            </label>
            <input
              id="filter-max-price"
              type="number"
              min="0"
              name="maxPrice"
              className="form-control"
              placeholder="15000"
              value={filters.maxPrice}
              onChange={handleChange}
            />
          </div>

          <div className="col-md-2">
            <label className="form-label small text-muted" htmlFor="filter-rating">
              Min Rating
            </label>
            <select
              id="filter-rating"
              name="minRating"
              className="form-select"
              value={filters.minRating}
              onChange={handleChange}
            >
              <option value="">Any</option>
              <option value="3">3.0+</option>
              <option value="3.5">3.5+</option>
              <option value="4">4.0+</option>
              <option value="4.5">4.5+</option>
            </select>
          </div>

          <div className="col-12 d-flex justify-content-end gap-2">
            <button
              type="button"
              className="btn btn-outline-secondary"
              onClick={handleReset}
            >
              Reset
            </button>
            <button
              type="submit"
              className="btn btn-primary px-4 rounded-pill d-inline-flex align-items-center gap-1"
            >
              <Search size={15} /> Search Hotels
            </button>
          </div>
        </div>
      </form>

      {error && (
        <div
          className="alert alert-danger d-flex justify-content-between align-items-center flex-wrap gap-2"
          role="alert"
        >
          <span>{error}</span>
          <button
            type="button"
            className="btn btn-sm btn-outline-danger"
            onClick={() => fetchHotels(filters, false)}
          >
            Retry
          </button>
        </div>
      )}

      {!error && notice && (
        <div className="alert alert-info py-2 small" role="alert">
          {notice}
        </div>
      )}

      {!error && hiddenTotal > 0 && (
        <div className="alert alert-warning d-flex justify-content-between align-items-center flex-wrap gap-2 py-2 small">
          <span>
            {hiddenTotal} real hotel listing(s) matched your city/name search but had no
            {hiddenByPrice > 0 ? " live price" : ""}
            {hiddenByPrice > 0 && hiddenByRating > 0 ? " or" : ""}
            {hiddenByRating > 0 ? " rating" : ""} metadata from OpenStreetMap.
          </span>
          <button
            type="button"
            className="btn btn-sm btn-outline-dark"
            onClick={() => fetchHotels(filters, true)}
          >
            Show all matching hotels
          </button>
        </div>
      )}

      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" role="status">
            <span className="visually-hidden">Loading hotels...</span>
          </div>
          <p className="text-muted small mt-2">Searching hotel listings...</p>
        </div>
      ) : error ? (
        <div className="card shadow-sm p-5 text-center text-muted">
          <h5>Hotel data is temporarily unavailable</h5>
          <p className="mb-3">
            Could not retrieve results from HotelService (port 8082). This is a
            connection or validation issue — not an empty search result.
          </p>
          <div>
            <button
              type="button"
              className="btn btn-primary btn-sm"
              onClick={() => fetchHotels(filters, false)}
            >
              Try Again
            </button>
          </div>
        </div>
      ) : hotels.length === 0 ? (
        <div className="card shadow-sm p-5 text-center text-muted">
          <h5>No hotels matched your search</h5>
          <p className="mb-0">
            {hiddenTotal > 0
              ? "Click 'Show all matching hotels' above to view hotels without live price or rating metadata."
              : "Try another city/hotel name or click Reset to browse available properties."}
          </p>
        </div>
      ) : (
        <div className="row">
          {hotels.map((hotel) => (
            <HotelCard
              key={hotel.bookableInternally && hotel.id ? `sp-${hotel.id}` : hotel.externalId || `${hotel.source}-${hotel.name}`}
              hotel={hotel}
            />
          ))}
        </div>
      )}
    </div>
  );
}

export default Hotels;
