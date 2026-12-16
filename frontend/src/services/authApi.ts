import { http, getCsrfToken } from './http'
import type { AuthResponse, Profile } from '../types/api'

export interface Credentials {
  email: string
  password: string
}

export interface Registration {
  fullName: string
  email: string
  password: string
}

export async function registerAccount(data: Registration) {
  return (await http.post<{ message: string }>('/auth/register', data)).data
}

export async function loginAccount(data: Credentials) {
  return (await http.post<AuthResponse>('/auth/login', data)).data
}

export async function logoutAccount() {
  return (await http.post<{ message: string }>('/auth/logout', {}, {
    headers: { 'X-CSRF-Token': getCsrfToken() ?? '' },
  })).data
}

export async function getMyProfile() {
  return (await http.get<Profile>('/users/me')).data
}

export async function updateMyProfile(data: Pick<Profile, 'fullName' | 'email'>) {
  return (await http.patch<Profile>('/users/me', data)).data
}

export async function changeMyPassword(currentPassword: string, newPassword: string) {
  return (await http.post<{ message: string }>('/users/me/password', { currentPassword, newPassword })).data
}
