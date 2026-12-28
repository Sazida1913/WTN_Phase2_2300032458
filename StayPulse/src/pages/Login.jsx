import { useState } from "react";
import { useNavigate, useLocation, Link } from "react-router-dom";
import {
  ArrowLeft,
  Building2,
  Eye,
  EyeOff,
  Lock,
  Mail,
  ShieldCheck
} from "lucide-react";
import { useAuth } from "../context/useAuth";
import { hotelCityTower } from "../utils/hotelImages";

function Login() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  const navigate = useNavigate();
  const location = useLocation();
  const { login, sessionMessage, clearSessionMessage } = useAuth();

  const successBanner = location.state?.successMessage || "";
  const infoBanner = sessionMessage || location.state?.message || "";
  const redirectTo = location.state?.from?.pathname || "/profile";

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");
    clearSessionMessage();

    if (!email.trim() || !password) {
      setError("Please enter both email and password.");
      return;
    }

    setLoading(true);
    try {
      await login(email, password);
      navigate(redirectTo, { replace: true });
    } catch (err) {
      const apiMessage = err.response?.data?.message;
      if (err.response?.status === 401) {
        setError(apiMessage || "Invalid email or password.");
      } else if (err.response?.status === 400) {
        setError(apiMessage || "Please check your email and password.");
      } else {
        setError(
          apiMessage ||
            "Login failed. Check your backend connection and try again."
        );
      }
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
                style={{ backgroundImage: `url(${hotelCityTower})` }}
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
                  <h3 className="fw-bold mb-2">Welcome back</h3>
                  <p className="small text-white-50 mb-3">
                    Sign in to access your personalized dashboard, manage
                    reservations, and book rooms seamlessly.
                  </p>
                  <div className="d-flex align-items-center gap-2 small text-light">
                    <ShieldCheck size={16} className="text-info" />
                    <span>Protected with JWT & BCrypt security</span>
                  </div>
                  <div className="mt-3">
                    <span className="badge bg-dark bg-opacity-50 fw-normal">
                      Illustrative hotel image
                    </span>
                  </div>
                </div>
              </div>

              <div className="col-md-7 p-4 p-lg-5 bg-white">
                <h2 className="fw-bold mb-1">Sign In</h2>
                <p className="text-muted mb-4">
                  Enter your StayPulse account credentials to continue.
                </p>

                {successBanner && (
                  <div className="alert alert-success py-2 small" role="alert">
                    {successBanner}
                  </div>
                )}

                {!successBanner && infoBanner && !error && (
                  <div className="alert alert-warning py-2 small" role="alert">
                    {infoBanner}
                  </div>
                )}

                <form onSubmit={handleSubmit} noValidate>
                  <div className="mb-3">
                    <label
                      className="form-label fw-medium small"
                      htmlFor="login-email"
                    >
                      Email Address
                    </label>
                    <div className="input-group">
                      <span className="input-group-text bg-light border-end-0">
                        <Mail size={16} className="text-secondary" />
                      </span>
                      <input
                        id="login-email"
                        type="email"
                        className="form-control border-start-0"
                        placeholder="you@example.com"
                        value={email}
                        onChange={(e) => setEmail(e.target.value)}
                        autoComplete="email"
                        required
                      />
                    </div>
                  </div>

                  <div className="mb-3">
                    <label
                      className="form-label fw-medium small"
                      htmlFor="login-password"
                    >
                      Password
                    </label>
                    <div className="position-relative">
                      <div className="input-group">
                        <span className="input-group-text bg-light border-end-0">
                          <Lock size={16} className="text-secondary" />
                        </span>
                        <input
                          id="login-password"
                          type={showPassword ? "text" : "password"}
                          className="form-control border-start-0 pe-5"
                          placeholder="Enter your password"
                          value={password}
                          onChange={(e) => setPassword(e.target.value)}
                          autoComplete="current-password"
                          required
                        />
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
                  </div>

                  {error && (
                    <div className="alert alert-danger py-2 small" role="alert">
                      {error}
                    </div>
                  )}

                  <button
                    type="submit"
                    className="btn btn-primary btn-lg w-100 rounded-pill mt-2"
                    disabled={loading}
                  >
                    {loading ? (
                      <span className="d-inline-flex align-items-center gap-2">
                        <span
                          className="spinner-border spinner-border-sm"
                          role="status"
                          aria-hidden="true"
                        />
                        Signing in...
                      </span>
                    ) : (
                      "Sign In"
                    )}
                  </button>
                </form>

                <p className="text-center text-muted small mt-4 mb-0">
                  New to StayPulse?{" "}
                  <Link to="/register" className="fw-semibold text-decoration-none">
                    Create an Account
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

export default Login;
