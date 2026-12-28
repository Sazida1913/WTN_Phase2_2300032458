import { Navigate, Link, useLocation } from "react-router-dom";
import { useAuth } from "../context/useAuth";

function ProtectedRoute({ children, allowedRoles }) {
  const { user, isAuthenticated, loading, sessionMessage } = useAuth();
  const location = useLocation();

  if (loading) {
    return (
      <div className="container mt-5 text-center">
        <div className="spinner-border text-primary" role="status">
          <span className="visually-hidden">Verifying session...</span>
        </div>
        <p className="mt-2 text-muted">Verifying your session...</p>
      </div>
    );
  }

  if (!isAuthenticated) {
    return (
      <Navigate
        to="/login"
        replace
        state={{
          from: location,
          message:
            sessionMessage || "Please log in to access this page."
        }}
      />
    );
  }

  if (
    allowedRoles &&
    allowedRoles.length > 0 &&
    !allowedRoles.includes(user.role)
  ) {
    return (
      <div className="container mt-5">
        <div className="row justify-content-center">
          <div className="col-md-6">
            <div className="card shadow p-4 text-center">
              <h2 className="text-danger mb-3">Access Denied</h2>
              <p className="text-muted mb-4">
                Your role (<strong>{user.role}</strong>) does not have
                permission to access this page.
              </p>
              <Link to="/profile" className="btn btn-primary">
                Go to Profile
              </Link>
            </div>
          </div>
        </div>
      </div>
    );
  }

  return children;
}

export default ProtectedRoute;
