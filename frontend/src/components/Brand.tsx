import { Link } from 'react-router-dom'
import { Icon } from './Icon'

export function Brand({ inverse = false }: { inverse?: boolean }) {
  return <Link to="/" className={`brand ${inverse ? 'brand-inverse' : ''}`} aria-label="TruthLens home">
    <span className="brand-mark"><Icon name="brand" size={22}/></span>
    <span>Truth<span className="brand-accent">Lens</span></span>
  </Link>
}
