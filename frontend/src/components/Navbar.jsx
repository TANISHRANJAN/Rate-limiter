import { NavLink } from 'react-router-dom';

export default function Navbar() {
  return (
    <nav className="navbar">
      <div className="navbar-brand">
        ⚡ Rate Limiter
      </div>
      <div className="navbar-links">
        <NavLink to="/" end className={({ isActive }) => isActive ? 'nav-link active' : 'nav-link'}>
          Dashboard
        </NavLink>
        <NavLink to="/clients" className={({ isActive }) => isActive ? 'nav-link active' : 'nav-link'}>
          Clients
        </NavLink>
        <NavLink to="/rules" className={({ isActive }) => isActive ? 'nav-link active' : 'nav-link'}>
          Rules
        </NavLink>
        <NavLink to="/test" className={({ isActive }) => isActive ? 'nav-link active' : 'nav-link'}>
          Live Test
        </NavLink>
      </div>
    </nav>
  );
}