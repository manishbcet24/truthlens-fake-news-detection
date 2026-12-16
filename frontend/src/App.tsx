import { lazy, Suspense } from 'react'
import { Navigate, Outlet, Route, Routes } from 'react-router-dom'
import { useAuth } from './context/AuthContext'
import { AppShell } from './components/AppShell'
import { PublicHeader } from './components/PublicHeader'
import { Spinner } from './components/Primitives'
const LandingPage = lazy(() => import('./pages/PublicPages').then(m => ({ default: m.LandingPage })))
const AboutPage = lazy(() => import('./pages/PublicPages').then(m => ({ default: m.AboutPage })))
const LoginPage = lazy(() => import('./pages/AuthPages').then(m => ({ default: m.LoginPage })))
const RegisterPage = lazy(() => import('./pages/AuthPages').then(m => ({ default: m.RegisterPage })))
const DashboardPage = lazy(() => import('./pages/DashboardPage').then(m => ({ default: m.DashboardPage })))
const DetectPage = lazy(() => import('./pages/DetectPages').then(m => ({ default: m.DetectPage })))
const ResultPage = lazy(() => import('./pages/DetectPages').then(m => ({ default: m.ResultPage })))
const HistoryPage = lazy(() => import('./pages/AccountPages').then(m => ({ default: m.HistoryPage })))
const ProfilePage = lazy(() => import('./pages/AccountPages').then(m => ({ default: m.ProfilePage })))
const AdminDashboardPage = lazy(() => import('./pages/AdminPages').then(m => ({ default: m.AdminDashboardPage })))
const AdminUsersPage = lazy(() => import('./pages/AdminPages').then(m => ({ default: m.AdminUsersPage })))
const AdminAnalysesPage = lazy(() => import('./pages/AdminPages').then(m => ({ default: m.AdminAnalysesPage })))
const ModelMetricsPage = lazy(() => import('./pages/AdminPages').then(m => ({ default: m.ModelMetricsPage })))

function PublicLayout() { return <><PublicHeader/><Outlet/></> }
function Protected({ admin = false }: { admin?: boolean }) {
  const { user, loading, isAdmin } = useAuth()
  if (loading) return <Spinner label="Restoring secure session"/>
  if (!user) return <Navigate to="/login" replace/>
  if (admin && !isAdmin) return <Navigate to="/dashboard" replace/>
  return <Outlet/>
}
export function App() {
  return <Suspense fallback={<Spinner label="Loading TruthLens"/>}><Routes>
    <Route element={<PublicLayout/>}><Route path="/" element={<LandingPage/>}/><Route path="/about" element={<AboutPage/>}/><Route path="/login" element={<LoginPage/>}/><Route path="/register" element={<RegisterPage/>}/></Route>
    <Route element={<Protected/>}><Route element={<AppShell/>}><Route path="/dashboard" element={<DashboardPage/>}/><Route path="/detect" element={<DetectPage/>}/><Route path="/result/:id" element={<ResultPage/>}/><Route path="/history" element={<HistoryPage/>}/><Route path="/profile" element={<ProfilePage/>}/></Route></Route>
    <Route element={<Protected admin/>}><Route element={<AppShell admin/>}><Route path="/admin" element={<AdminDashboardPage/>}/><Route path="/admin/users" element={<AdminUsersPage/>}/><Route path="/admin/analyses" element={<AdminAnalysesPage/>}/><Route path="/admin/model-metrics" element={<ModelMetricsPage/>}/></Route></Route>
    <Route path="*" element={<Navigate to="/" replace/>}/>
  </Routes></Suspense>
}
