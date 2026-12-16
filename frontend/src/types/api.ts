export type RoleName = 'USER' | 'ADMIN'
export type NewsLabel = 'REAL' | 'FAKE'

export interface AppUser {
  id: number
  fullName: string
  email: string
  roles: RoleName[]
}

export interface AuthResponse {
  accessToken: string
  tokenType: 'Bearer'
  expiresAt: string
  csrfToken: string
  user: AppUser
}

export interface Profile extends AppUser {
  createdAt: string
  updatedAt: string
}

export interface PredictionResult {
  id: number
  label: NewsLabel
  confidence: number
  modelVersion: string
  preview: string
  createdAt: string
}

export interface HistoryItem {
  id: number
  preview: string
  label: NewsLabel
  confidence: number
  modelVersion: string
  createdAt: string
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface LabelCount {
  label: NewsLabel
  count: number
}

export interface DashboardSummary {
  totalAnalyses: number
  realPredictions: number
  fakePredictions: number
  predictionStatistics: LabelCount[]
  recentActivity: Array<{
    id: number
    preview: string
    label: NewsLabel
    confidence: number
    createdAt: string
  }>
  modelTestAccuracy: number | null
}

export interface AdminSummary {
  totalUsers: number
  totalAnalyses: number
  fakePredictions: number
  realPredictions: number
  resultDistribution: LabelCount[]
}

export interface AdminTrend {
  day: string
  total: number
  real: number
  fake: number
}

export interface AdminUser {
  id: number
  fullName: string
  email: string
  enabled: boolean
  roles: RoleName[]
  createdAt: string
}

export interface AdminAnalysis {
  id: number
  userEmail: string
  label: NewsLabel
  confidence: number
  modelVersion: string
  createdAt: string
}

export interface ModelMetrics {
  id: number
  modelVersion: string
  algorithm: string
  vectorizer: string
  evaluationMetrics: Record<string, unknown> & {
    accuracy?: number
    precision_macro?: number
    recall_macro?: number
    f1_macro?: number
    f1_weighted?: number
    confusion_matrix_labels_fake_real?: number[][]
    confidence_calibrated?: boolean
  }
  datasetReference: string
  evaluatedAt: string
}
