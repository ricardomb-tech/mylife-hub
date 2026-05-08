import { Injectable, inject, signal } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, catchError, of, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  Activity,
  ActivityCategory,
  ActivityLogEntry,
  ActivityRequest,
  ActivityStats,
  ActivityStatus,
  ActivityStep,
  EnergyLevel,
  HeatmapEntry
} from '../../shared/models/activity.model';
import { ApiResponse } from '../../shared/models/api-response.model';
import { Page } from '../../shared/models/page.model';

@Injectable({ providedIn: 'root' })
export class ActivityService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = `${environment.apiUrl}/activities`;

  readonly activities = signal<Activity[]>([]);
  readonly totalElements = signal<number>(0);
  readonly loading = signal<boolean>(false);
  readonly error = signal<string | null>(null);
  readonly stats = signal<ActivityStats | null>(null);
  readonly todayActivities = signal<Activity[]>([]);
  readonly templates = signal<Activity[]>([]);
  readonly heatmap = signal<HeatmapEntry[]>([]);

  private currentPage = 0;
  private currentSize = 10;

  loadActivities(page = 0, size = 10, status?: ActivityStatus, category?: ActivityCategory): void {
    this.loading.set(true);
    this.error.set(null);
    this.currentPage = page;
    this.currentSize = size;

    let params = new HttpParams().set('page', page).set('size', size);
    if (status) params = params.set('status', status);
    if (category) params = params.set('category', category);

    this.http.get<ApiResponse<Page<Activity>>>(this.apiUrl, { params })
      .pipe(catchError(err => { this.error.set(err.error?.message ?? 'Error al cargar actividades'); return of(null); }))
      .subscribe(response => {
        this.loading.set(false);
        if (response?.data) {
          this.activities.set(response.data.content);
          this.totalElements.set(response.data.totalElements);
        }
      });
  }

  createActivity(request: ActivityRequest): Observable<ApiResponse<Activity>> {
    return this.http.post<ApiResponse<Activity>>(this.apiUrl, request).pipe(
      tap(() => this.loadActivities(this.currentPage, this.currentSize)),
      catchError(err => { this.error.set(err.error?.message ?? 'Error al crear actividad'); throw err; })
    );
  }

  updateActivity(id: number, request: ActivityRequest): Observable<ApiResponse<Activity>> {
    return this.http.put<ApiResponse<Activity>>(`${this.apiUrl}/${id}`, request).pipe(
      tap(response => {
        if (response?.data) {
          this.activities.update(list => list.map(a => a.id === id ? response.data : a));
        }
      }),
      catchError(err => { this.error.set(err.error?.message ?? 'Error al actualizar actividad'); throw err; })
    );
  }

  deleteActivity(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`).pipe(
      tap(() => {
        this.activities.update(list => list.filter(a => a.id !== id));
        this.totalElements.update(n => n - 1);
      }),
      catchError(err => { this.error.set(err.error?.message ?? 'Error al eliminar actividad'); throw err; })
    );
  }

  updateStatus(id: number, status: ActivityStatus, note?: string, energyLevel?: EnergyLevel): Observable<ApiResponse<Activity>> {
    return this.http.patch<ApiResponse<Activity>>(`${this.apiUrl}/${id}/status`, { status, note, energyLevel }).pipe(
      tap(response => {
        if (response?.data) {
          this.activities.update(list => list.map(a => a.id === id ? response.data : a));
          this.loadStats();
        }
      }),
      catchError(err => { this.error.set(err.error?.message ?? 'Error al actualizar estado'); throw err; })
    );
  }

  loadToday(): void {
    this.http.get<ApiResponse<Activity[]>>(`${this.apiUrl}/today`)
      .pipe(catchError(() => of(null)))
      .subscribe(response => { if (response?.data) this.todayActivities.set(response.data); });
  }

  loadStats(): void {
    this.http.get<ApiResponse<ActivityStats>>(`${this.apiUrl}/stats`)
      .pipe(catchError(() => of(null)))
      .subscribe(response => { if (response?.data) this.stats.set(response.data); });
  }

  loadHeatmap(days = 90): void {
    this.http.get<ApiResponse<HeatmapEntry[]>>(`${this.apiUrl}/heatmap`, { params: { days } })
      .pipe(catchError(() => of(null)))
      .subscribe(response => { if (response?.data) this.heatmap.set(response.data); });
  }

  loadTemplates(): void {
    this.http.get<ApiResponse<Activity[]>>(`${this.apiUrl}/templates`)
      .pipe(catchError(() => of(null)))
      .subscribe(response => { if (response?.data) this.templates.set(response.data); });
  }

  createFromTemplate(templateId: number): Observable<ApiResponse<Activity>> {
    return this.http.post<ApiResponse<Activity>>(`${this.apiUrl}/templates/${templateId}/use`, {}).pipe(
      tap(() => this.loadActivities(this.currentPage, this.currentSize)),
      catchError(err => { this.error.set(err.error?.message ?? 'Error al usar plantilla'); throw err; })
    );
  }

  getLog(activityId: number): Observable<ApiResponse<ActivityLogEntry[]>> {
    return this.http.get<ApiResponse<ActivityLogEntry[]>>(`${this.apiUrl}/${activityId}/log`).pipe(
      catchError(err => { throw err; })
    );
  }

  getSteps(activityId: number): Observable<ApiResponse<ActivityStep[]>> {
    return this.http.get<ApiResponse<ActivityStep[]>>(`${this.apiUrl}/${activityId}/steps`).pipe(
      catchError(err => { throw err; })
    );
  }

  addStep(activityId: number, description: string, position?: number): Observable<ApiResponse<ActivityStep>> {
    return this.http.post<ApiResponse<ActivityStep>>(`${this.apiUrl}/${activityId}/steps`, { description, position: position ?? 0 }).pipe(
      catchError(err => { throw err; })
    );
  }

  toggleStep(activityId: number, stepId: number): Observable<ApiResponse<ActivityStep>> {
    return this.http.patch<ApiResponse<ActivityStep>>(`${this.apiUrl}/${activityId}/steps/${stepId}/toggle`, {}).pipe(
      catchError(err => { throw err; })
    );
  }

  deleteStep(activityId: number, stepId: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${activityId}/steps/${stepId}`).pipe(
      catchError(err => { throw err; })
    );
  }
}