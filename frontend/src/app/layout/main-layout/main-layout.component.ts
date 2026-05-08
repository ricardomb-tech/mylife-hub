import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatTooltipModule } from '@angular/material/tooltip';
import { CommonModule } from '@angular/common';
import { AuthService } from '../../core/services/auth.service';

interface NavItem {
  label: string;
  icon: string;
  route: string;
  disabled: boolean;
}

@Component({
  selector: 'app-main-layout',
  templateUrl: './main-layout.component.html',
  styleUrl: './main-layout.component.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    CommonModule,
    RouterLink,
    RouterLinkActive,
    RouterOutlet,
    MatButtonModule,
    MatIconModule,
    MatTooltipModule
  ]
})
export class MainLayoutComponent {
  readonly authService = inject(AuthService);
  readonly isSidebarCollapsed = signal(false);
  readonly isLightMode = signal(localStorage.getItem('theme') === 'light');

  readonly navItems: NavItem[] = [
    { label: 'Dashboard', icon: 'dashboard', route: '/dashboard', disabled: false },
    { label: 'Actividades', icon: 'check_circle', route: '/activities', disabled: false },
    { label: 'Proyectos', icon: 'folder', route: '/projects', disabled: true },
    { label: 'Aprendizaje', icon: 'school', route: '/learning', disabled: true },
    { label: 'Música', icon: 'music_note', route: '/music', disabled: true }
  ];

  constructor() {
    this.applyTheme();
  }

  toggleSidebar() {
    this.isSidebarCollapsed.update(v => !v);
  }

  toggleTheme() {
    this.isLightMode.update(v => !v);
    localStorage.setItem('theme', this.isLightMode() ? 'light' : 'dark');
    this.applyTheme();
  }

  private applyTheme() {
    if (this.isLightMode()) {
      document.documentElement.classList.add('light-mode');
    } else {
      document.documentElement.classList.remove('light-mode');
    }
  }

  get pageTitle(): string {
    return 'MyLife Hub';
  }
}


