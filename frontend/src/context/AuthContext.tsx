import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { loginAccount, logoutAccount, registerAccount, type Credentials, type Registration } from '../services/authApi'
import { clearSession, primeCsrfToken, refreshSession, setSession } from '../services/http'
import type { AppUser } from '../types/api'

interface AuthContextValue {
  user: AppUser | null
  loading: boolean
  isAdmin: boolean
  signIn(credentials: Credentials): Promise<void>
  signUp(data: Registration): Promise<void>
  signOut(): Promise<void>
  updateUser(user: AppUser): void
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AppUser | null>(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    let mounted = true
    const expire = () => {
      clearSession()
      setUser(null)
    }
    window.addEventListener('truthlens:session-expired', expire)
    void (async () => {
      try {
        await primeCsrfToken()
        const session = await refreshSession()
        if (mounted) {
          setSession(session.accessToken, session.csrfToken)
          setUser(session.user)
        }
      } catch {
        clearSession()
      } finally {
        if (mounted) setLoading(false)
      }
    })()
    return () => {
      mounted = false
      window.removeEventListener('truthlens:session-expired', expire)
    }
  }, [])

  const signIn = useCallback(async (credentials: Credentials) => {
    const session = await loginAccount(credentials)
    setSession(session.accessToken, session.csrfToken)
    setUser(session.user)
  }, [])

  const signUp = useCallback(async (data: Registration) => {
    await registerAccount(data)
  }, [])

  const signOut = useCallback(async () => {
    try { await logoutAccount() } finally {
      clearSession()
      setUser(null)
    }
  }, [])

  const value = useMemo<AuthContextValue>(() => ({
    user,
    loading,
    isAdmin: user?.roles.includes('ADMIN') ?? false,
    signIn,
    signUp,
    signOut,
    updateUser: setUser,
  }), [user, loading, signIn, signUp, signOut])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth must be used inside AuthProvider.')
  return context
}
