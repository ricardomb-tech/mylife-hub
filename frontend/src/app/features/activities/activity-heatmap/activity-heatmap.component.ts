import {
  ChangeDetectionStrategy, Component, OnInit, inject, signal, computed
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatTooltipModule } from '@angular/material/tooltip';
import { ActivityService } from '../activity.service';
import { HeatmapEntry } from '../../../shared/models/activity.model';

interface HeatmapCell {
  date: string;
  count: number;
  label: string;
}

@Component({
  selector: 'app-activity-heatmap',
  templateUrl: './activity-heatmap.component.html',
  styleUrl: './activity-heatmap.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [CommonModule, MatTooltipModule]
})
export class ActivityHeatmapComponent implements OnInit {
  private readonly svc = inject(ActivityService);

  readonly DAYS = 365;
  readonly weeks = computed<HeatmapCell[][]>(() => {
    const data = this.svc.heatmap();
    const map = new Map<string, number>(data.map(e => [e.date, e.count]));
    const today = new Date();
    const cells: HeatmapCell[] = [];

    for (let i = this.DAYS - 1; i >= 0; i--) {
      const d = new Date(today);
      d.setDate(today.getDate() - i);
      const key = d.toISOString().substring(0, 10);
      cells.push({ 
        date: key, 
        count: map.get(key) ?? 0, 
        label: this.formatLabel(key, map.get(key) ?? 0) 
      });
    }

    // Group into weeks (Sun→Sat)
    const grid: HeatmapCell[][] = [];
    const startPad = cells[0] ? new Date(cells[0].date).getDay() : 0;
    let week: HeatmapCell[] = Array(startPad).fill({ date: '', count: -1, label: '' });
    for (const cell of cells) {
      week.push(cell);
      if (week.length === 7) { grid.push(week); week = []; }
    }
    if (week.length) grid.push(week);
    return grid;
  });

  readonly months = computed(() => {
    const w = this.weeks();
    const result: { label: string; col: number }[] = [];
    let lastMonth = '';
    w.forEach((week, i) => {
      const month = week.find(c => c.date)?.date?.substring(0, 7) ?? '';
      if (month && month !== lastMonth) {
        result.push({ label: this.monthLabel(month), col: i });
        lastMonth = month;
      }
    });
    return result;
  });

  ngOnInit(): void {

    this.svc.loadHeatmap(this.DAYS);
  }


  intensityClass(count: number): string {
    if (count < 0) return 'empty';
    if (count === 0) return 'i0';
    if (count === 1) return 'i1';
    if (count <= 3) return 'i2';
    if (count <= 5) return 'i3';
    return 'i4';
  }

  private formatLabel(date: string, count: number): string {
    if (!date) return '';
    const d = new Date(date + 'T00:00:00');
    const fmt = d.toLocaleDateString('es-ES', { weekday: 'short', day: 'numeric', month: 'short' });
    return count === 0 ? `${fmt} — sin completadas` : `${fmt} — ${count} completada${count > 1 ? 's' : ''}`;
  }

  private monthLabel(ym: string): string {
    const [y, m] = ym.split('-');
    return new Date(+y, +m - 1, 1).toLocaleDateString('es-ES', { month: 'short' });
  }

  readonly dayLabels = ['Dom', 'Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb'];
}