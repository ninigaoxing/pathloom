import { get, post, put } from './http'
import type {
  Course,
  DashboardData,
  DiagnoseResult,
  GraphData,
  LoginResp,
  StudyPlan,
  UserProfile
} from '../types'

export const authApi = {
  login: (username: string, password: string) =>
    post<LoginResp>('/api/auth/login', { username, password }),
  register: (username: string, password: string, nickname: string) =>
    post<LoginResp>('/api/auth/register', { username, password, nickname }),
  me: () => get<UserProfile>('/api/auth/me'),
  updateProfile: (payload: Partial<UserProfile>) =>
    put<UserProfile>('/api/auth/profile', payload)
}

export const courseApi = {
  list: () => get<Course[]>('/api/courses')
}

export const graphApi = {
  load: (courseId: number) => get<GraphData>('/api/graph', { courseId })
}

export const planApi = {
  active: () => get<StudyPlan | null>('/api/plans/active'),
  generate: (payload: {
    courseId: number
    goal: string
    deadline?: string | null
    weeklyHours: number
  }) => post<StudyPlan>('/api/plans/generate', payload),
  toggle: (taskId: number) => post<StudyPlan>(`/api/plans/tasks/${taskId}/toggle`),
  adjust: (taskId: number, payload: { title?: string; estMinutes?: number }) =>
    put<StudyPlan>(`/api/plans/tasks/${taskId}`, payload),
  move: (taskId: number, direction: 'up' | 'down') =>
    post<StudyPlan>(`/api/plans/tasks/${taskId}/move`, null, { direction })
}

export const diagnoseApi = {
  submit: (payload: {
    courseId: number
    stem: string
    myAnswer?: string
    correctAnswer?: string
  }) => post<DiagnoseResult>('/api/diagnose', payload),
  history: (courseId?: number) =>
    get<DiagnoseResult[]>('/api/diagnose/history', courseId ? { courseId } : undefined)
}

export const dashboardApi = {
  load: (courseId?: number) =>
    get<DashboardData>('/api/dashboard', courseId ? { courseId } : undefined)
}
