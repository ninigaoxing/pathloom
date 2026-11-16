export interface UserProfile {
  id: number
  username: string
  nickname: string
  major?: string
  targetCourse?: string
  weeklyHours: number
  preference: string
  onboarded: boolean
}

export interface LoginResp {
  token: string
  user: UserProfile
}

export interface Course {
  id: number
  code: string
  name: string
  description?: string
  accent: string
  sortOrder: number
}

export interface KnowledgePoint {
  id: number
  courseId: number
  code: string
  name: string
  chapter: string
  summary?: string
  difficulty: number
  estMinutes: number
  sortOrder: number
}

export interface GraphNode {
  id: number
  code: string
  name: string
  chapter: string
  summary?: string
  difficulty: number
  estMinutes: number
  mastery: number
}

export interface GraphEdge {
  source: number
  target: number
  type: 'prerequisite' | 'related'
}

export interface GraphStats {
  total: number
  avgMastery: number
  weakCount: number
  strongCount: number
}

export interface GraphData {
  course: Course
  nodes: GraphNode[]
  edges: GraphEdge[]
  stats: GraphStats
}

export interface PlanTask {
  id: number
  weekIndex: number
  kpId?: number
  kpName?: string
  title: string
  detail?: string
  estMinutes: number
  status: 'todo' | 'done'
}

export interface PlanWeek {
  weekIndex: number
  theme: string
  minutes: number
  doneCount: number
  totalCount: number
  tasks: PlanTask[]
}

export interface StudyPlan {
  id: number
  goalId: number
  courseId: number
  courseName: string
  goal: string
  deadline?: string
  weeklyHours: number
  source: 'AI' | 'RULE'
  summary?: string
  totalWeeks: number
  progress: number
  usedAi: boolean
  weeks: PlanWeek[]
}

export interface DiagnoseResult {
  id: number
  kpId?: number
  kpName?: string
  chapter?: string
  cause?: string
  suggestion?: string
  practice?: string
  masteryBefore?: number
  masteryAfter?: number
  delta: number
  usedAi?: boolean
  createdAt: string
}

export interface Metric {
  key: string
  label: string
  value: string
  unit: string
  hint: string
}

export interface RadarItem {
  name: string
  mastery: number
}

export interface DayItem {
  date: string
  label: string
  minutes: number
  today: boolean
}

export interface WeakItem {
  kpId: number
  name: string
  chapter: string
  mastery: number
  difficulty: number
}

export interface TaskBrief {
  id: number
  title: string
  estMinutes: number
  kpId?: number
  done: boolean
}

export interface DashboardData {
  greeting: string
  courseId?: number
  courseName: string
  avgMastery: number
  weekMinutes: number
  streakDays: number
  weakCount: number
  planProgress: number
  metrics: Metric[]
  radar: RadarItem[]
  week: DayItem[]
  weakPoints: WeakItem[]
  todayTasks: TaskBrief[]
  hasPlan: boolean
}
