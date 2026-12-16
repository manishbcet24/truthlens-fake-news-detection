import { http } from './http'
import type {
  AdminAnalysis,
  AdminSummary,
  AdminTrend,
  AdminUser,
  DashboardSummary,
  HistoryItem,
  ModelMetrics,
  PageResponse,
  PredictionResult,
} from '../types/api'

export async function createPrediction(text: string) {
  return (await http.post<PredictionResult>('/predictions', { text })).data
}

export async function getPrediction(id: number) {
  return (await http.get<PredictionResult>(`/predictions/${id}`)).data
}

export async function getHistory(params: { q?: string; label?: string; page?: number; size?: number }) {
  return (await http.get<PageResponse<HistoryItem>>('/predictions', { params })).data
}

export async function deletePrediction(id: number) {
  await http.delete(`/predictions/${id}`)
}

export async function getDashboardSummary() {
  return (await http.get<DashboardSummary>('/dashboard/summary')).data
}

export async function getAdminSummary() {
  return (await http.get<AdminSummary>('/admin/summary')).data
}

export async function getAdminTrends(days = 7) {
  return (await http.get<AdminTrend[]>('/admin/trends', { params: { days } })).data
}

export async function getAdminUsers(params: { q?: string; page?: number; size?: number }) {
  return (await http.get<PageResponse<AdminUser>>('/admin/users', { params })).data
}

export async function setUserEnabled(id: number, enabled: boolean) {
  return (await http.patch<AdminUser>(`/admin/users/${id}/status`, { enabled })).data
}

export async function getAdminAnalyses(params: { page?: number; size?: number }) {
  return (await http.get<PageResponse<AdminAnalysis>>('/admin/analyses', { params })).data
}

export async function getModelMetrics() {
  return (await http.get<ModelMetrics[]>('/admin/model-metrics')).data
}
