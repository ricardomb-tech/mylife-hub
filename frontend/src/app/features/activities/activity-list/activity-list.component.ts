import {
  ChangeDetectionStrategy, Component, DestroyRef,
  OnInit, inject, signal
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CommonModule } from '@angular/common';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatChipsModule } from '@angular/material/chips';
import { MatDialogModule, MatDialog } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSelectModule } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { MatTooltipModule } from '@angular/material/tooltip';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { Activity, ActivityCategory, ActivityStatus, EnergyLevel, RecurrencePattern } from '../../../shared/models/activity.model';
import { ActivityService } from '../activity.service';
import { ActivityFormComponent } from '../activity-form/activity-form.component';
import { ConfirmDialogComponent } from '../../../shared/components/confirm-dialog/confirm-dialog.component';
import { ActivityStepsComponent } from '../activity-steps/activity-steps.component';
import { ActivityHeatmapComponent } from '../activity-heatmap/activity-heatmap.component';
import { FocusModeComponent } from '../focus-mode/focus-mode.component';

@Component({
  selector: 'app-activity-list',
  templateUrl: './activity-list.component.html',
  styleUrl: './activity-list.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    CommonModule, FormsModule,
    MatButtonModule, MatCardModule, MatChipsModule, MatDialogModule,
    MatFormFieldModule, MatIconModule, MatMenuModule, MatPaginatorModule,
    MatProgressSpinnerModule, MatSelectModule, MatTableModule, MatTooltipModule,
    ActivityFormComponent, ActivityStepsComponent, ActivityHeatmapComponent, FocusModeComponent
  ]
})
export class ActivityListComponent implements OnInit {
  readonly svc = inject(ActivityService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly route = inject(ActivatedRoute);

  readonly categories: ActivityCategory[] = ['WORK', 'PERSONAL', 'HEALTH', 'LEARNING', 'OTHER'];

  selectedStatus: ActivityStatus | null = null;
  selectedCategory: ActivityCategory | null = null;
  pageSize = 10;
  pageIndex = 0;

  showForm = signal(false);
  editingActivity = signal<Activity | null>(null);
  expandedSteps = signal<Set<number>>(new Set());
  focusActivity = signal<Activity | null>(null);
  showTemplates = signal(false);
  showHeatmap = signal(false);

  ngOnInit(): void {
    this.svc.loadActivities();
    this.svc.loadStats();

    this.route.queryParams.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(params => {
      if (params['action'] === 'new') this.openForm();
    });
  }

  onFilterChange(): void {
    this.pageIndex = 0;
    this.loadCurrentPage();
  }

  onPage(event: PageEvent): void {
    this.pageSize = event.pageSize;
    this.pageIndex = event.pageIndex;
    this.loadCurrentPage();
  }

  private loadCurrentPage(): void {
    const status = this.selectedStatus && (this.selectedStatus as any) !== 'null' ? this.selectedStatus : undefined;
    const category = this.selectedCategory && (this.selectedCategory as any) !== 'null' ? this.selectedCategory : undefined;
    this.svc.loadActivities(this.pageIndex, this.pageSize, status, category);
  }




  openForm(activity: Activity | null = null): void {
    this.editingActivity.set(activity);
    this.showForm.set(true);
  }

  closeForm(): void {
    this.showForm.set(false);
    this.editingActivity.set(null);
  }

  onFormSaved(): void {
    this.closeForm();
    this.svc.loadStats();
    this.loadCurrentPage();
    if (this.showTemplates()) this.svc.loadTemplates();
  }



  changeStatus(activity: Activity, status: ActivityStatus): void {
    this.svc.updateStatus(activity.id, status)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: () => this.svc.loadStats() });
  }

  private readonly dialog = inject(MatDialog);

  deleteActivity(activity: Activity): void {
    const dialogRef = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: '¿Eliminar Actividad?',
        message: `Esta acción no se puede deshacer. ¿Estás seguro de que quieres eliminar "${activity.title}"?`,
        confirmText: 'Sí, eliminar',
        cancelText: 'No, mantener'
      },
      maxWidth: '400px'
    });

    dialogRef.afterClosed()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(result => {
        if (result) {
          this.svc.deleteActivity(activity.id)
            .pipe(takeUntilDestroyed(this.destroyRef))
            .subscribe({ next: () => this.svc.loadStats() });
        }
      });
  }


  toggleSteps(activityId: number): void {
    this.expandedSteps.update(set => {
      const next = new Set(set);
      next.has(activityId) ? next.delete(activityId) : next.add(activityId);
      return next;
    });
  }

  isStepsExpanded(activityId: number): boolean {
    return this.expandedSteps().has(activityId);
  }

  startFocus(activity: Activity): void {
    this.focusActivity.set(activity);
  }

  toggleHeatmap(): void {
    if (!this.showHeatmap()) this.svc.loadHeatmap();
    this.showHeatmap.update(v => !v);
  }

  toggleTemplates(): void {
    if (!this.showTemplates()) this.svc.loadTemplates();
    this.showTemplates.update(v => !v);
  }

  useTemplate(template: Activity): void {
    this.svc.createFromTemplate(template.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: () => this.svc.loadStats() });
  }

  statusLabel(status: ActivityStatus): string {
    const labels: Record<ActivityStatus, string> = { PENDING: 'Pendiente', IN_PROGRESS: 'En Progreso', DONE: 'Completada' };
    return labels[status];
  }

  recurrenceLabel(pattern: RecurrencePattern): string {
    const labels: Record<RecurrencePattern, string> = { NONE: '', DAILY: 'Diaria', WEEKLY: 'Semanal', WEEKDAYS: 'Lun–Vie', MONTHLY: 'Mensual' };
    return labels[pattern];
  }

  energyIcon(level?: EnergyLevel): string {
    const icons: Record<EnergyLevel, string> = { HIGH: '⚡', MEDIUM: '✓', LOW: '😴' };
    return level ? icons[level] : '';
  }

  formatTime(time?: any): string {
    if (!time) return '';
    if (typeof time === 'string') return time.substring(0, 5);
    return `${String(time.hour).padStart(2, '0')}:${String(time.minute).padStart(2, '0')}`;
  }

  formatMinutes(minutes: number): string {
    if (minutes < 60) return `${minutes}m`;
    const h = Math.floor(minutes / 60), m = minutes % 60;
    return m > 0 ? `${h}h ${m}m` : `${h}h`;
  }

  efficiencyPercent(a: Activity): number | null {
    if (!a.estimatedMinutes || !a.actualMinutes || a.actualMinutes === 0) return null;
    return Math.round((a.estimatedMinutes / a.actualMinutes) * 100);
  }

  efficiencyClass(pct: number): string {
    return pct >= 100 ? 'eff-fast' : pct >= 70 ? 'eff-ok' : 'eff-slow';
  }
}