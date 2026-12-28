import { useEffect, useRef, useState } from "react";
import { Link, NavLink, useNavigate } from "react-router-dom";
import {
  Building2,
  CalendarCheck,
  ChevronDown,
  LayoutDashboard,
  LogOut,
  Menu,
  ShieldCheck,
  User,
  X
} from "lucide-react";
import { useAuth } from "../context/useAuth";

function getInitials(name = "") {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return "U";
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

function Navbar() {
  const { isAuthenticated, user, logout } = useAuth();
  const navigate = useNavigate();

  const [menuOpen, setMenuOpen] = useState(false);
  const [dropdownOpen, setDropdownOpen] = useState(false);
  const dropdownRef = useRef(null);

  useEffect(() => {
    function handleOutsideClick(event) {
      if (dropdownRef.current && !dropdownRef.current.contains(event.target)) {
        setDropdownOpen(false);
      }
    }
    document.addEventListener("mousedown", handleOutsideClick);
    return () => document.removeEventListener("mousedown", handleOutsideClick);
  }, []);

  const closeAll = () => {
    setMenuOpen(false);
    setDropdownOpen(false);
  };

  const handleLogout = () => {
    closeAll();
    logout();
    navigate("/login", { replace: true });
  };

  return (
    <nav className="navbar navbar-expand-lg navbar-dark sp-navbar sticky-top">
      <div className="container">
        <Link
          className="navbar-brand fw-bold d-flex align-items-center gap-2"
          to="/"
          onClick={closeAll}
        >
          <span
            className="d-inline-flex align-items-center justify-content-center rounded-3 bg-white text-primary"
            style={{ width: "34px", height: "34px" }}
          >
            <Building2 size={20} />
          </span>
          <span>StayPulse</span>
        </Link>

        <button
          type="button"
          className="navbar-toggler border-0"
          aria-label="Toggle navigation"
          aria-expanded={menuOpen}
          onClick={() => setMenuOpen((prev) => !prev)}
        >
          {menuOpen ? <X size={24} /> : <Menu size={24} />}
        </button>

        <div className={`collapse navbar-collapse ${menuOpen ? "show" : ""}`}>
          <ul className="navbar-nav me-auto mb-2 mb-lg-0 ms-lg-3 gap-lg-1">
            <li className="nav-item">
              <NavLink
                end
                to="/"
                className={({ isActive }) =>
                  `nav-link sp-nav-link ${isActive ? "active" : ""}`
                }
                onClick={closeAll}
              >
                Home
              </NavLink>
            </li>
            <li className="nav-item">
              <NavLink
                to="/hotels"
                className={({ isActive }) =>
                  `nav-link sp-nav-link ${isActive ? "active" : ""}`
                }
                onClick={closeAll}
              >
                Hotels
              </NavLink>
            </li>
            {isAuthenticated && (
              <li className="nav-item">
                <NavLink
                  to="/my-bookings"
                  className={({ isActive }) =>
                    `nav-link sp-nav-link ${isActive ? "active" : ""}`
                  }
                  onClick={closeAll}
                >
                  My Bookings
                </NavLink>
              </li>
            )}
            {isAuthenticated &&
              (user?.role === "MANAGER" || user?.role === "ADMIN") && (
                <li className="nav-item">
                  <NavLink
                    to="/manager"
                    className={({ isActive }) =>
                      `nav-link sp-nav-link ${isActive ? "active" : ""}`
                    }
                    onClick={closeAll}
                  >
                    Manager
                  </NavLink>
                </li>
              )}
            {isAuthenticated && user?.role === "ADMIN" && (
              <li className="nav-item">
                <NavLink
                  to="/admin"
                  className={({ isActive }) =>
                    `nav-link sp-nav-link ${isActive ? "active" : ""}`
                  }
                  onClick={closeAll}
                >
                  Admin
                </NavLink>
              </li>
            )}
          </ul>

          {isAuthenticated ? (
            <div
              className="d-flex align-items-center gap-2 position-relative mt-2 mt-lg-0"
              ref={dropdownRef}
            >
              <span className="text-white-50 small d-none d-xl-inline">
                Welcome, <strong className="text-white">{user?.name}</strong>
              </span>

              <button
                type="button"
                className="btn btn-light btn-sm rounded-pill d-flex align-items-center gap-2 pe-3 ps-1 py-1 shadow-sm"
                aria-expanded={dropdownOpen}
                onClick={() => setDropdownOpen((prev) => !prev)}
              >
                <span className="sp-avatar">{getInitials(user?.name)}</span>
                <span className="fw-semibold text-dark text-truncate" style={{ maxWidth: "120px" }}>
                  {user?.name || "Account"}
                </span>
                <ChevronDown size={15} className="text-secondary" />
              </button>

              {dropdownOpen && (
                <div className="dropdown-menu show sp-profile-dropdown position-absolute top-100">
                  <div className="px-3 py-2 border-bottom mb-1">
                    <div className="fw-semibold text-dark text-truncate">
                      {user?.name}
                    </div>
                    <div className="small text-muted text-truncate">
                      {user?.email}
                    </div>
                    <span className="badge bg-primary bg-opacity-10 text-primary mt-1">
                      {user?.role}
                    </span>
                  </div>

                  <Link
                    to="/profile"
                    className="sp-dropdown-item"
                    onClick={closeAll}
                  >
                    <User size={16} />
                    <span>My Profile & Dashboard</span>
                  </Link>

                  <Link
                    to="/my-bookings"
                    className="sp-dropdown-item"
                    onClick={closeAll}
                  >
                    <CalendarCheck size={16} />
                    <span>My Bookings</span>
                  </Link>

                  {(user?.role === "MANAGER" || user?.role === "ADMIN") && (
                    <Link
                      to="/manager"
                      className="sp-dropdown-item"
                      onClick={closeAll}
                    >
                      <LayoutDashboard size={16} />
                      <span>Manager Dashboard</span>
                    </Link>
                  )}

                  {user?.role === "ADMIN" && (
                    <Link
                      to="/admin"
                      className="sp-dropdown-item"
                      onClick={closeAll}
                    >
                      <ShieldCheck size={16} />
                      <span>Admin Dashboard</span>
                    </Link>
                  )}

                  <div className="border-top my-1" />

                  <button
                    type="button"
                    className="sp-dropdown-item danger"
                    onClick={handleLogout}
                  >
                    <LogOut size={16} />
                    <span>Logout</span>
                  </button>
                </div>
              )}
            </div>
          ) : (
            <div className="d-flex align-items-center gap-2 mt-2 mt-lg-0">
              <Link
                to="/login"
                className="btn btn-outline-light btn-sm px-3 rounded-pill"
                onClick={closeAll}
              >
                Login
              </Link>
              <Link
                to="/register"
                className="btn btn-light btn-sm px-3 rounded-pill fw-semibold text-primary"
                onClick={closeAll}
              >
                Create Account
              </Link>
            </div>
          )}
        </div>
      </div>
    </nav>
  );
}

export default Navbar;
