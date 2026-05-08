import {
  ChangeDetectionStrategy, Component, DestroyRef,
  EventEmitter, Input, OnInit, Output, inject, signal
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatIconModule } from '@angular/material/icon';
import { CommonModule } from '@angular/common';
import {
  Activity, ActivityCategory, ActivityPriority,
  ActivityStatus, EnergyLevel, RecurrencePattern
} from '../../../shared/models/activity.model';
import { ActivityService } from '../activity.service';

@Component({
  selector: 'app-activity-form',
  templateUrl: './activity-form.component.html',
  styleUrl: './activity-form.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule, ReactiveFormsModule, MatButtonModule, MatCheckboxModule, MatIconModule]
})
export class ActivityFormComponent implements OnInit {
  @Input() activity: Activity | null = null;
  @Output() saved = new EventEmitter<void>();
  @Output() cancel = new EventEmitter<void>();

  private readonly fb = inject(FormBuilder);
  private readonly activityService = inject(ActivityService);
  private readonly destroyRef = inject(DestroyRef);

  readonly categories: ActivityCategory[] = ['WORK', 'PERSONAL', 'HEALTH', 'LEARNING', 'OTHER'];
  readonly priorities: ActivityPriority[] = ['LOW', 'MEDIUM', 'HIGH'];
  readonly statuses: ActivityStatus[] = ['PENDING', 'IN_PROGRESS', 'DONE'];
  readonly energyLevels: { value: EnergyLevel; label: string; icon: string }[] = [
    { value: 'HIGH', label: 'Alta', icon: '⚡' },
    { value: 'MEDIUM', label: 'Media', icon: '✓' },
    { value: 'LOW', label: 'Baja', icon: '😴' }
  ];
  readonly recurrencePatterns: { value: RecurrencePattern; label: string }[] = [
    { value: 'NONE', label: 'Sin repetición' },
    { value: 'DAILY', label: 'Cada día' },
    { value: 'WEEKLY', label: 'Cada semana' },
    { value: 'WEEKDAYS', label: 'Días laborales (Lun–Vie)' },
    { value: 'MONTHLY', label: 'Cada mes' }
  ];
  readonly availableIcons = [
    'fitness_center', 'work', 'school', 'favorite', 'shopping_cart',
    'restaurant', 'flight', 'payments', 'home', 'laptop', 'code',
    'menu_book', 'brush', 'sports_esports', 'self_improvement', 'pets'
  ];
  readonly suggestions = [
    { title: 'Correr', icon: 'fitness_center', category: 'HEALTH' },
    { title: 'Almuerzo', icon: 'restaurant', category: 'PERSONAL' },
    { title: 'Dormir', icon: 'hotel', category: 'PERSONAL' },
    { title: 'Lavar', icon: 'home', category: 'PERSONAL' },
    { title: 'Leer', icon: 'menu_book', category: 'LEARNING' },
    { title: 'Trabajar', icon: 'work', category: 'WORK' },
    { title: 'Estudiar', icon: 'school', category: 'LEARNING' },
    { title: 'Ejercicio', icon: 'fitness_center', category: 'HEALTH' }
  ];

  readonly submitting = signal(false);
  readonly errorMessage = signal<string | null>(null);

  form = this.fb.group({
    title: ['', [Validators.required, Validators.maxLength(200)]],
    description: [''],
    category: ['PERSONAL' as ActivityCategory, Validators.required],
    priority: ['MEDIUM' as ActivityPriority, Validators.required],
    status: ['PENDING' as ActivityStatus],
    scheduledDate: [''],
    scheduledTime: [''],
    recurrencePattern: ['NONE' as RecurrencePattern],
    recurrenceEndDate: [''],
    estimatedMinutes: [null as number | null, [Validators.min(1), Validators.max(1440)]],
    energyLevel: [null as EnergyLevel | null],
    isTemplate: [false],
    icon: ['favorite']
  });

  get isRecurring(): boolean {
    return this.form.get('recurrencePattern')?.value !== 'NONE';
  }

  ngOnInit(): void {
    if (this.activity) {
      this.form.patchValue({
        title: this.activity.title,
        description: this.activity.description ?? '',
        category: this.activity.category,
        priority: this.activity.priority,
        status: this.activity.status,
        scheduledDate: this.activity.scheduledDate ?? '',
        scheduledTime: this.activity.scheduledTime ? this.activity.scheduledTime.substring(0, 5) : '',
        recurrencePattern: this.activity.recurrencePattern ?? 'NONE',
        recurrenceEndDate: this.activity.recurrenceEndDate ?? '',
        estimatedMinutes: this.activity.estimatedMinutes ?? null,
        energyLevel: this.activity.energyLevel ?? null,
        isTemplate: this.activity.isTemplate ?? false,
        icon: this.activity.icon ?? 'favorite'
      });
    }
  }

  private toApiTime(t: string | null | undefined): string | null {
    if (!t || t.trim() === '') return null;
    return t.length === 5 ? `${t}:00` : t;
  }

  statusLabel(s: ActivityStatus): string {
    return { PENDING: 'Pendiente', IN_PROGRESS: 'En Progreso', DONE: 'Completada' }[s];
  }

  selectSuggestion(s: any): void {
    this.form.patchValue({ title: s.title, icon: s.icon, category: s.category });
  }

  onSubmit(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    this.submitting.set(true);
    this.errorMessage.set(null);

    const v = this.form.getRawValue();
    const request = {
      title: v.title!,
      description: v.description || null,
      category: v.category!,
      priority: v.priority!,
      status: v.status || 'PENDING',
      scheduledDate: v.scheduledDate || null,
      scheduledTime: this.toApiTime(v.scheduledTime),
      recurrencePattern: v.recurrencePattern || 'NONE',
      recurrenceEndDate: (v.recurrenceEndDate && v.recurrenceEndDate !== '') ? v.recurrenceEndDate : null,
      estimatedMinutes: v.estimatedMinutes || null,
      energyLevel: v.energyLevel || null,
      isTemplate: v.isTemplate ?? false,
      icon: v.icon || 'favorite'
    };

    const obs$ = this.activity
      ? this.activityService.updateActivity(this.activity.id, request as any)
      : this.activityService.createActivity(request as any);

    obs$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => { this.submitting.set(false); this.saved.emit(); },
      error: (err) => {
        this.submitting.set(false);
        this.errorMessage.set(err.error?.message || err.message || 'Error al guardar actividad');
      }
    });
  }
}