import { Link, NavLink } from 'react-router-dom'
import { Brand } from './Brand'
import { Button } from './Primitives'

export function PublicHeader() {
  return <header className="public-header">
    <Brand inverse/>
    <nav className="public-nav" aria-label="Main navigation">
      <NavLink to="/" end>Home</NavLink>
      <Link to="/detect">Detect News</Link>
      <Link to="/about">About</Link>
    </nav>
    <div className="public-actions">
      <Link to="/login" className="login-link">Login</Link>
      <Link to="/register"><Button variant="primary" className="header-register">Register</Button></Link>
    </div>
  </header>
}
