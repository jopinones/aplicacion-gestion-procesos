import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatIconModule } from '@angular/material/icon';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, MatToolbarModule, MatIconModule],
  template: `
    <mat-toolbar color="primary" role="banner">
      <mat-icon aria-hidden="true">school</mat-icon>
      <span style="margin-left:8px;">Gestión de Evaluaciones – Superintendencia de Educación</span>
    </mat-toolbar>
    <main>
      <router-outlet />
    </main>
  `,
  styles: [`
    mat-toolbar { position: sticky; top: 0; z-index: 100; }
    main { min-height: calc(100vh - 64px); }
  `],
})
export class AppComponent {}
