import { ChangeDetectionStrategy, Component, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { ActivityService } from '../activities/activity.service';
import { AuthService } from '../../core/services/auth.service';
import { Router } from '@angular/router';

import { ActivityHeatmapComponent } from '../activities/activity-heatmap/activity-heatmap.component';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, MatIconModule, MatButtonModule, ActivityHeatmapComponent],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DashboardComponent implements OnInit {
  private readonly activityService = inject(ActivityService);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);


  readonly stats = this.activityService.stats;
  readonly todayActivities = this.activityService.todayActivities;
  readonly currentUser = this.authService.currentUser;
  readonly today = new Date();

  ngOnInit(): void {

    this.activityService.loadStats();
    this.activityService.loadToday();
  }

  createNewActivity(): void {
    this.router.navigate(['/activities'], { queryParams: { action: 'new' } });
  }

  viewReports(): void {
    // For now, redirect to activities until reports are implemented
    this.router.navigate(['/activities']);
  }


  getGreeting(): string {
    const hour = new Date().getHours();
    if (hour < 12) return 'Buenos días';
    if (hour < 18) return 'Buenas tardes';
    return 'Buenas noches';
  }

  formatTime(time?: any): string {
    if (!time) return '';
    if (typeof time === 'string') return time;
    const h = String(time.hour).padStart(2, '0');
    const m = String(time.minute).padStart(2, '0');
    return `${h}:${m}`;
  }

  getTotalCount(): number {
    const s = this.stats();
    if (!s) return 0;
    return s.totalPending + s.totalInProgress + s.totalDone;
  }
}

