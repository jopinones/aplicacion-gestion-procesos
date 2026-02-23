import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./features/bandeja/bandeja.component').then(m => m.BandejaComponent),
  },
  { path: '**', redirectTo: '' },
];
