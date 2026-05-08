export type ActivityCategory = 'WORK' | 'PERSONAL' | 'HEALTH' | 'LEARNING' | 'OTHER';
export type ActivityPriority = 'LOW' | 'MEDIUM' | 'HIGH';
export type ActivityStatus = 'PENDING' | 'IN_PROGRESS' | 'DONE';
export type RecurrencePattern = 'NONE' | 'DAILY' | 'WEEKLY' | 'WEEKDAYS' | 'MONTHLY';
export type EnergyLevel = 'HIGH' | 'MEDIUM' | 'LOW';

export interface Activity {
  id: number;
  title: string;
  description?: string;
  category: ActivityCategory;
  priority: ActivityPriority;
  status: ActivityStatus;
  scheduledDate?: string;
  scheduledTime?: string;
  recurrencePattern: RecurrencePattern;
  recurrenceEndDate?: string;
  estimatedMinutes?: number;
  startedAt?: string;
  completedAt?: string;
  actualMinutes?: number;
  energyLevel?: EnergyLevel;
  projectId?: number;
  isTemplate: boolean;
  stepCount: number;
  completedStepCount: number;
  icon?: string;
  userId: number;
  createdAt: string;
  updatedAt: string;
}

export interface ActivityRequest {
  title: string;
  description?: string;
  category: ActivityCategory;
  priority: ActivityPriority;
  status?: ActivityStatus;
  scheduledDate?: string;
  scheduledTime?: string;
  recurrencePattern?: RecurrencePattern;
  recurrenceEndDate?: string;
  estimatedMinutes?: number;
  energyLevel?: EnergyLevel;
  projectId?: number;
  isTemplate?: boolean;
  icon?: string;
}

export interface ActivityStats {
  totalPending: number;
  totalInProgress: number;
  totalDone: number;
  completedThisWeek: number;
  createdThisWeek: number;
  avgCompletionMinutes: number | null;
  weeklyCompletionRate: number;
  currentStreak: number;
  longestStreak: number;
}

export interface ActivityStep {
  id: number;
  description: string;
  completed: boolean;
  position: number;
  completedAt?: string;
  createdAt: string;
}

export interface ActivityLogEntry {
  id: number;
  fromStatus?: ActivityStatus;
  toStatus?: ActivityStatus;
  note?: string;
  createdAt: string;
}

export interface HeatmapEntry {
  date: string;
  count: number;
}