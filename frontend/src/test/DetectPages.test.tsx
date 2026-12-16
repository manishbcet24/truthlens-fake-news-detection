import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'
import { DetectPage } from '../pages/DetectPages'

const { createPrediction } = vi.hoisted(() => ({ createPrediction: vi.fn() }))
vi.mock('../services/predictionApi', () => ({ createPrediction: (...args: unknown[]) => createPrediction(...args) }))

function RouteMarker() { const location = useLocation(); return <p>Current page: {location.pathname}</p> }

describe('news analysis form', () => {
  it('enforces minimum text length and navigates after a successful API response', async () => {
    const user = userEvent.setup()
    createPrediction.mockResolvedValueOnce({ id: 73, label: 'REAL', confidence: 0.8, modelVersion: 'test', preview: 'news preview', createdAt: '2026-01-01T00:00:00Z' })
    render(<MemoryRouter initialEntries={['/detect']}><Routes><Route path="/detect" element={<DetectPage/>}/><Route path="/result/:id" element={<RouteMarker/>}/></Routes></MemoryRouter>)

    const textarea = screen.getByLabelText(/article text/i)
    const submit = screen.getByRole('button', { name: /analyze article/i })
    expect(submit).toBeDisabled()
    await user.type(textarea, 'A short text.')
    expect(submit).toBeDisabled()
    await user.clear(textarea)
    await user.type(textarea, 'This is a sufficiently long news article for a prediction request.')
    expect(submit).toBeEnabled()
    await user.click(submit)

    await waitFor(() => expect(screen.getByText('Current page: /result/73')).toBeInTheDocument())
    expect(createPrediction).toHaveBeenCalledWith('This is a sufficiently long news article for a prediction request.')
  })
})
