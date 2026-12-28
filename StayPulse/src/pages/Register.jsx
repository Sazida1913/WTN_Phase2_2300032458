import { useState } from "react";
import { useNavigate, Link } from "react-router-dom";
import {
  ArrowLeft,
  Building2,
  CheckCircle2,
  Eye,
  EyeOff,
  Lock,
  Mail,
  Phone,
  User
} from "lucide-react";
import api from "../services/api";
import { hotelHeritagePalace } from "../utils/hotelImages";

function Register() {
  const navigate = useNavigate();

  const [formData, setFormData] = useState({
    name: "",
    email: "",
    phone: "",
    password: ""
  });

  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState("");
  const [fieldErrors, setFieldErrors] = useState({});
  const [loading, setLoading] = useState(false);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({
      ...prev,
      [name]: value
    }));
    if (fieldErrors[name]) {
      setFieldErrors((prev) => ({ ...prev, [name]: "" }));
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setFieldErrors({});

    const nextFieldErrors = {};
    if (!formData.name.trim()) {
      nextFieldErrors.name = "Full name is required.";
    }
    if (!formData.email.trim()) {
      nextFieldErrors.email = "Email address is required.";
    }
    if (!/^[0-9+\-\s()]{7,20}$/.test(formData.phone.trim())) {
      nextFieldErrors.phone = "Enter a valid phone number (7–20 digits).";
    }
    if (formData.password.length < 8) {
      nextFieldErrors.password = "Password must contain at least 8 characters.";
    }

    if (Object.keys(nextFieldErrors).length > 0) {
      setFieldErrors(nextFieldErrors);
      return;
    }

    setLoading(true);
    try {
      await api.post("/api/auth/register", {
        name: formData.name.trim(),
        email: formData.email.trim(),
        phone: formData.phone.trim(),
        password: formData.password
      });

      navigate("/login", {
        replace: true,
        state: {
          successMessage: "Registration successful! Please sign in."
        }
      });
    } catch (err) {
      const data = err.response?.data;
      if (data?.fieldErrors) {
        setFieldErrors(data.fieldErrors);
      }
      setError(
        data?.message ||
          "Registration failed. Check your backend connection."
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="sp-auth-wrapper sp-fade-in">
      <div className="container">
        <div className="mb-3">
          <Link
            to="/"
            className="btn btn-link text-decoration-none text-secondary ps-0 d-inline-flex align-items-center gap-1"
          >
            <ArrowLeft size={16} /> Back to Home
          </Link>
        </div>

        <div className="row justify-content-center">
          <div className="col-lg-10 col-xl-9">
            <div className="sp-auth-card row g-0">
              <div
                className="col-md-5 sp-auth-visual"
                style={{ backgroundImage: `url(${hotelHeritagePalace})` }}
              >
                <div className="sp-auth-visual-content">
                  <div className="d-inline-flex align-items-center gap-2 mb-3">
                    <span
                      className="rounded-3 bg-white text-primary d-inline-flex align-items-center justify-content-center"
                      style={{ width: "36px", height: "36px" }}
                    >
                      <Building2 size={20} />
                    </span>
                    <span className="fw-bold fs-4">StayPulse</span>
                  </div>
                  <h3 className="fw-bold mb-2">Join StayPulse</h3>
                  <p className="small text-white-50 mb-3">
                    Create your free account to unlock seamless room bookings and
                    manage every trip from one dashboard.
                  </p>
                  <ul className="list-unstyled small mb-0 d-flex flex-column gap-2">
                    <li className="d-flex align-items-center gap-2">
                      <CheckCircle2 size={15} className="text-info" />
                      <span>Instant in-app booking confirmation</span>
                    </li>
                    <li className="d-flex align-items-center gap-2">
                      <CheckCircle2 size={15} className="text-info" />
                      <span>Track upcoming & completed stays</span>
                    </li>
                    <li className="d-flex align-items-center gap-2">
                      <CheckCircle2 size={15} className="text-info" />
                      <span>Transparent server-verified pricing</span>
                    </li>
                  </ul>
                  <div className="mt-3">
                    <span className="badge bg-dark bg-opacity-50 fw-normal">
                      Illustrative hotel image
                    </span>
                  </div>
                </div>
              </div>

              <div className="col-md-7 p-4 p-lg-5 bg-white">
                <h2 className="fw-bold mb-1">Create Account</h2>
                <p className="text-muted mb-4">
                  Register as a StayPulse customer in seconds.
                </p>

                <form onSubmit={handleSubmit} noValidate>
                  <div className="mb-3">
                    <label
                      className="form-label fw-medium small"
                      htmlFor="register-name"
                    >
                      Full Name
                    </label>
                    <div className="input-group has-validation">
                      <span className="input-group-text bg-light border-end-0">
                        <User size={16} className="text-secondary" />
                      </span>
                      <input
                        id="register-name"
                        type="text"
                        name="name"
                        placeholder="Enter your full name"
                        className={`form-control border-start-0 ${
                          fieldErrors.name ? "is-invalid" : ""
                        }`}
                        value={formData.name}
                        onChange={handleChange}
                        autoComplete="name"
                        required
                      />
                      {fieldErrors.name && (
                        <div className="invalid-feedback">{fieldErrors.name}</div>
                      )}
                    </div>
                  </div>

                  <div className="mb-3">
                    <label
                      className="form-label fw-medium small"
                      htmlFor="register-email"
                    >
                      Email Address
                    </label>
                    <div className="input-group has-validation">
                      <span className="input-group-text bg-light border-end-0">
                        <Mail size={16} className="text-secondary" />
                      </span>
                      <input
                        id="register-email"
                        type="email"
                        name="email"
                        placeholder="you@example.com"
                        className={`form-control border-start-0 ${
                          fieldErrors.email ? "is-invalid" : ""
                        }`}
                        value={formData.email}
                        onChange={handleChange}
                        autoComplete="email"
                        required
                      />
                      {fieldErrors.email && (
                        <div className="invalid-feedback">{fieldErrors.email}</div>
                      )}
                    </div>
                  </div>

                  <div className="mb-3">
                    <label
                      className="form-label fw-medium small"
                      htmlFor="register-phone"
                    >
                      Phone Number
                    </label>
                    <div className="input-group has-validation">
                      <span className="input-group-text bg-light border-end-0">
                        <Phone size={16} className="text-secondary" />
                      </span>
                      <input
                        id="register-phone"
                        type="tel"
                        name="phone"
                        placeholder="+91 98765 43210"
                        className={`form-control border-start-0 ${
                          fieldErrors.phone ? "is-invalid" : ""
                        }`}
                        value={formData.phone}
                        onChange={handleChange}
                        autoComplete="tel"
                        required
                      />
                      {fieldErrors.phone && (
                        <div className="invalid-feedback">{fieldErrors.phone}</div>
                      )}
                    </div>
                  </div>

                  <div className="mb-3">
                    <label
                      className="form-label fw-medium small"
                      htmlFor="register-password"
                    >
                      Password
                    </label>
                    <div className="position-relative">
                      <div className="input-group has-validation">
                        <span className="input-group-text bg-light border-end-0">
                          <Lock size={16} className="text-secondary" />
                        </span>
                        <input
                          id="register-password"
                          type={showPassword ? "text" : "password"}
                          name="password"
                          placeholder="Minimum 8 characters"
                          className={`form-control border-start-0 pe-5 ${
                            fieldErrors.password ? "is-invalid" : ""
                          }`}
                          value={formData.password}
                          onChange={handleChange}
                          minLength={8}
                          maxLength={72}
                          autoComplete="new-password"
                          required
                        />
                        {fieldErrors.password && (
                          <div className="invalid-feedback">
                            {fieldErrors.password}
                          </div>
                        )}
                      </div>
                      <button
                        type="button"
                        className="sp-password-toggle"
                        aria-label={
                          showPassword ? "Hide password" : "Show password"
                        }
                        onClick={() => setShowPassword((prev) => !prev)}
                      >
                        {showPassword ? <EyeOff size={17} /> : <Eye size={17} />}
                      </button>
                    </div>
                    <div className="form-text">
                      Use 8–72 characters. Passwords are securely hashed with BCrypt.
                    </div>
                  </div>

                  {error && (
                    <div className="alert alert-danger py-2 small" role="alert">
                      {error}
                    </div>
                  )}

                  <button
                    type="submit"
                    className="btn btn-success btn-lg w-100 rounded-pill mt-2"
                    disabled={loading}
                  >
                    {loading ? (
                      <span className="d-inline-flex align-items-center gap-2">
                        <span
                          className="spinner-border spinner-border-sm"
                          role="status"
                          aria-hidden="true"
                        />
                        Creating Account...
                      </span>
                    ) : (
                      "Create Account"
                    )}
                  </button>
                </form>

                <p className="text-center text-muted small mt-4 mb-0">
                  Already have an account?{" "}
                  <Link to="/login" className="fw-semibold text-decoration-none">
                    Sign In
                  </Link>
                </p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

export default Register;
