import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { LandingPage, AboutPage } from '../pages/PublicPages'

vi.mock('../context/AuthContext', () => ({ useAuth: () => ({ user: null }) }))

describe('public TruthLens pages', () => {
  beforeEach(() => {})

  it('renders the landing content and signup actions', () => {
    render(<MemoryRouter><LandingPage/></MemoryRouter>)
    expect(screen.getByRole('heading', { name: /see beyond the headline/i })).toBeInTheDocument()
    expect(screen.getByText(/predictions are model estimates/i)).toBeInTheDocument()
    expect(screen.getAllByRole('link', { name: /try truthlens|create your account/i }).length).toBeGreaterThan(0)
  })

  it('explains the model limitations on the about page', () => {
    render(<MemoryRouter><AboutPage/></MemoryRouter>)
    expect(screen.getByRole('heading', { name: /use ai as a signal/i })).toBeInTheDocument()
    expect(screen.getByText(/does not verify sources/i)).toBeInTheDocument()
  })
})
