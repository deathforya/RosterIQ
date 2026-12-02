import { useEffect, useState } from 'react'
import { AuthContext } from './authContext.js'
import { authService } from '../services/authService'

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('rosteriq_token'))
  const [user, setUser] = useState(() => {
    const raw = localStorage.getItem('rosteriq_user')
    return raw ? JSON.parse(raw) : null
  })
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    const restore = async () => {
      if (token && !user) {
        try {
          const me = await authService.me()
          setUser(me)
          localStorage.setItem('rosteriq_user', JSON.stringify(me))
        } catch {
          localStorage.removeItem('rosteriq_token')
          localStorage.removeItem('rosteriq_user')
          setToken(null)
          setUser(null)
        }
      }
      setLoading(false)
    }
    restore()
  }, [token, user])

  useEffect(() => {
    const onUnauthorized = () => {
      setToken(null)
      setUser(null)
    }
    window.addEventListener('rosteriq:unauthorized', onUnauthorized)
    return () => window.removeEventListener('rosteriq:unauthorized', onUnauthorized)
  }, [])

  const login = async (credentials) => {
    const data = await authService.login(credentials)
    localStorage.setItem('rosteriq_token', data.accessToken)
    localStorage.removeItem('rosteriq_authError')
    setToken(data.accessToken)
    const me = await authService.me()
    setUser(me)
    localStorage.setItem('rosteriq_user', JSON.stringify(me))
    return me
  }

  const logout = () => {
    localStorage.removeItem('rosteriq_token')
    localStorage.removeItem('rosteriq_user')
    setToken(null)
    setUser(null)
  }

  return (
    <AuthContext.Provider value={{ token, user, loading, login, logout, isAuthenticated: !!token }}>
      {children}
    </AuthContext.Provider>
  )
}
