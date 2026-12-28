import { Link } from "react-router-dom";
import { Building2 } from "lucide-react";

function Footer() {
  return (
    <footer className="sp-footer text-light py-4 mt-5">
      <div className="container d-flex flex-column flex-md-row justify-content-between align-items-center gap-3">
        <div className="d-flex align-items-center gap-2 fw-semibold">
          <Building2 size={18} className="text-info" />
          <span>StayPulse Hotel Booking</span>
        </div>
        <div className="d-flex gap-3 small">
          <Link to="/" className="text-secondary text-decoration-none">
            Home
          </Link>
          <Link to="/hotels" className="text-secondary text-decoration-none">
            Hotels
          </Link>
        </div>
        <span className="text-secondary small">
          © {new Date().getFullYear()} StayPulse. All rights reserved.
        </span>
      </div>
    </footer>
  );
}

export default Footer;
