import { Routes } from '@angular/router';
import { ShellComponent } from './layout/shell.component';
import { patientGuard, staffGuard } from './core/auth.guard';

export const routes: Routes = [
  { path: 'login', loadComponent: () => import('./pages/login.component').then(m => m.LoginComponent) },
  { path: 'inscription', loadComponent: () => import('./pages/register.component').then(m => m.RegisterComponent) },
  {
    path: 'espace-patient',
    canActivate: [patientGuard],
    loadComponent: () => import('./pages/portal.component').then(m => m.PortalComponent)
  },
  {
    path: '',
    component: ShellComponent,
    canActivate: [staffGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'tableau-de-bord' },
      { path: 'tableau-de-bord', loadComponent: () => import('./pages/dashboard.component').then(m => m.DashboardComponent) },
      { path: 'agenda', loadComponent: () => import('./pages/agenda.component').then(m => m.AgendaComponent) },
      { path: 'patients', loadComponent: () => import('./pages/patients.component').then(m => m.PatientsComponent) },
      { path: 'medecins', loadComponent: () => import('./pages/doctors.component').then(m => m.DoctorsComponent) },
      { path: 'conges', loadComponent: () => import('./pages/timeoff.component').then(m => m.TimeOffComponent) }
    ]
  },
  { path: '**', redirectTo: '' }
];
