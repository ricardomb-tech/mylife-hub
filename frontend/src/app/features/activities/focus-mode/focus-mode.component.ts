import {
  ChangeDetectionStrategy, Component, DestroyRef,
  EventEmitter, Input, OnDestroy, OnInit, Output, inject, signal
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatIconModule } from '@angular/material/icon';
import { Activity, EnergyLevel } from '../../../shared/models/activity.model';
import { ActivityService } from '../activity.service';

type Phase = 'WORK' | 'BREAK';

@Component({
  selector: 'app-focus-mode',
  templateUrl: './focus-mode.component.html',
  styleUrl: './focus-mode.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule, FormsModule, MatIconModule]
})
export class FocusModeComponent implements OnInit, OnDestroy {
  @Input({ required: true }) activity!: Activity;
  @Output() closed = new EventEmitter<void>();
  @Output() completed = new EventEmitter<void>();

  private readonly svc = inject(ActivityService);
  private readonly destroyRef = inject(DestroyRef);
  private timer: ReturnType<typeof setInterval> | null = null;

  readonly WORK_SECS = 25 * 60;
  readonly BREAK_SECS = 5 * 60;

  readonly phase = signal<Phase>('WORK');
  readonly timeLeft = signal(this.WORK_SECS);
  readonly isRunning = signal(false);
  readonly pomodoros = signal(0);
  readonly showDonePrompt = signal(false);
  readonly completionNote = signal('');
  readonly energyLevel = signal<EnergyLevel>('MEDIUM');

  readonly energyOptions: { value: EnergyLevel; label: string; icon: string }[] = [
    { value: 'HIGH', label: 'Alta', icon: '⚡' },
    { value: 'MEDIUM', label: 'Media', icon: '✓' },
    { value: 'LOW', label: 'Baja', icon: '😴' }
  ];

  ngOnInit(): void {
    if (this.activity.status === 'PENDING') {
      this.svc.updateStatus(this.activity.id, 'IN_PROGRESS')
        .pipe(takeUntilDestroyed(this.destroyRef)).subscribe();
    }
  }

  ngOnDestroy(): void {
    this.clearTimer();
  }

  get timeDisplay(): string {
    const t = this.timeLeft();
    const m = Math.floor(t / 60).toString().padStart(2, '0');
    const s = (t % 60).toString().padStart(2, '0');
    return `${m}:${s}`;
  }

  get progressAngle(): number {
    const total = this.phase() === 'WORK' ? this.WORK_SECS : this.BREAK_SECS;
    return (1 - this.timeLeft() / total) * 360;
  }

  startPause(): void {
    if (this.isRunning()) {
      this.clearTimer();
      this.isRunning.set(false);
    } else {
      this.isRunning.set(true);
      this.timer = setInterval(() => {
        const t = this.timeLeft() - 1;
        if (t <= 0) {
          this.clearTimer();
          this.isRunning.set(false);
          this.onPhaseEnd();
        } else {
          this.timeLeft.set(t);
        }
      }, 1000);
    }
  }

  reset(): void {
    this.clearTimer();
    this.isRunning.set(false);
    this.timeLeft.set(this.phase() === 'WORK' ? this.WORK_SECS : this.BREAK_SECS);
  }

  skip(): void {
    this.clearTimer();
    this.isRunning.set(false);
    this.onPhaseEnd();
  }

  markDone(): void {
    this.clearTimer();
    this.isRunning.set(false);
    this.showDonePrompt.set(true);
  }

  confirmDone(): void {
    this.svc.updateStatus(
      this.activity.id, 'DONE',
      this.completionNote() || undefined,
      this.energyLevel()
    ).pipe(takeUntilDestroyed(this.destroyRef))
     .subscribe({ next: () => { this.completed.emit(); this.closed.emit(); } });
  }

  cancelDone(): void {
    this.showDonePrompt.set(false);
  }

  private onPhaseEnd(): void {
    if (this.phase() === 'WORK') {
      this.pomodoros.update(n => n + 1);
      this.showDonePrompt.set(true);
    } else {
      this.phase.set('WORK');
      this.timeLeft.set(this.WORK_SECS);
    }
  }

  startBreak(): void {
    this.showDonePrompt.set(false);
    this.phase.set('BREAK');
    this.timeLeft.set(this.BREAK_SECS);
  }

  private clearTimer(): void {
    if (this.timer) { clearInterval(this.timer); this.timer = null; }
  }
}