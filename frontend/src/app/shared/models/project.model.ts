export interface Project {
  id: number;
  name: string;
  description?: string;
  status: 'PLANNING' | 'ACTIVE' | 'PAUSED' | 'COMPLETED';
}
