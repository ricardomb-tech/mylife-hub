import {
  ChangeDetectionStrategy, Component, DestroyRef,
  Input, OnInit, inject, signal, computed
} from '@angular/core';

import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatIconModule } from '@angular/material/icon';
import { ActivityService } from '../activity.service';
import { ActivityStep } from '../../../shared/models/activity.model';
import { MatDialog } from '@angular/material/dialog';
import { ConfirmDialogComponent } from '../../../shared/components/confirm-dialog/confirm-dialog.component';

@Component({

  selector: 'app-activity-steps',
  templateUrl: './activity-steps.component.html',
  styleUrl: './activity-steps.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule, FormsModule, MatIconModule]
})
export class ActivityStepsComponent implements OnInit {
  @Input({ required: true }) activityId!: number;

  private readonly svc = inject(ActivityService);
  private readonly destroyRef = inject(DestroyRef);

  readonly steps = signal<ActivityStep[]>([]);
  readonly loading = signal(false);
  readonly adding = signal(false);
  newStepText = '';

  ngOnInit(): void {
    this.loadSteps();
  }

  loadSteps(): void {
    this.loading.set(true);
    this.svc.getSteps(this.activityId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: r => { this.steps.set(r.data ?? []); this.loading.set(false); },
        error: () => this.loading.set(false)
      });
  }

  addStep(): void {
    const text = this.newStepText.trim();
    if (!text) return;
    this.adding.set(true);
    this.svc.addStep(this.activityId, text)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: r => {
          this.steps.update(list => [...list, r.data]);
          this.newStepText = '';
          this.adding.set(false);
        },
        error: () => this.adding.set(false)
      });
  }

  toggleStep(step: ActivityStep): void {
    this.svc.toggleStep(this.activityId, step.id)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({ next: r => this.steps.update(list => list.map(s => s.id === step.id ? r.data : s)) });
  }

  private readonly dialog = inject(MatDialog);

  deleteStep(step: ActivityStep): void {
    const dialogRef = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: '¿Eliminar Paso?',
        message: '¿Estás seguro de que quieres eliminar este paso de la actividad?',
        confirmText: 'Sí, eliminar',
        cancelText: 'No, mantener'
      },
      maxWidth: '350px'
    });

    dialogRef.afterClosed()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(result => {
        if (result) {
          this.svc.deleteStep(this.activityId, step.id)
            .pipe(takeUntilDestroyed(this.destroyRef))
            .subscribe({ next: () => this.steps.update(list => list.filter(s => s.id !== step.id)) });
        }
      });
  }



  readonly completedCount = computed(() => this.steps().filter(s => s.completed).length);
  readonly totalCount = computed(() => this.steps().length);
  readonly progressPercent = computed(() => {
    if (this.totalCount() === 0) return 0;
    return Math.round((this.completedCount() / this.totalCount()) * 100);
  });

}