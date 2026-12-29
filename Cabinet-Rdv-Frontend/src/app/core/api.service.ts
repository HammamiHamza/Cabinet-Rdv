import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import {
  AgendaConfig, Appointment, AppointmentRequest, Dashboard, Doctor, Patient, PortalAppointment,
  PortalBooking, Status, TimeOff, TimeOffRequest
} from './models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);

  // ---- patients
  patients(q = '') {
    return this.http.get<Patient[]>('/api/patients', { params: q ? { q } : {} });
  }
  savePatient(p: Patient) {
    return p.id
      ? this.http.put<Patient>(`/api/patients/${p.id}`, p)
      : this.http.post<Patient>('/api/patients', p);
  }
  deletePatient(id: number) {
    return this.http.delete<void>(`/api/patients/${id}`);
  }

  // ---- médecins et congés
  doctors() {
    return this.http.get<Doctor[]>('/api/doctors');
  }
  saveDoctor(d: Doctor) {
    return d.id
      ? this.http.put<Doctor>(`/api/doctors/${d.id}`, d)
      : this.http.post<Doctor>('/api/doctors', d);
  }
  timeOff(doctorId?: number | null, from?: string, to?: string) {
    const params: Record<string, string> = {};
    if (doctorId != null) { params['doctorId'] = String(doctorId); }
    if (from) { params['from'] = from; }
    if (to) { params['to'] = to; }
    return this.http.get<TimeOff[]>('/api/time-off', { params });
  }
  createTimeOff(r: TimeOffRequest) {
    return this.http.post<TimeOff>('/api/time-off', r);
  }
  deleteTimeOff(id: number) {
    return this.http.delete<void>(`/api/time-off/${id}`);
  }

  // ---- rendez-vous
  appointments(from: string, to: string, doctorId?: number | null) {
    const params: Record<string, string> = { from, to };
    if (doctorId != null) { params['doctorId'] = String(doctorId); }
    return this.http.get<Appointment[]>('/api/appointments', { params });
  }
  saveAppointment(id: number | null, r: AppointmentRequest) {
    return id
      ? this.http.put<Appointment>(`/api/appointments/${id}`, r)
      : this.http.post<Appointment>('/api/appointments', r);
  }
  setStatus(id: number, status: Status) {
    return this.http.patch<Appointment>(`/api/appointments/${id}/status`, { status });
  }
  deleteAppointment(id: number) {
    return this.http.delete<void>(`/api/appointments/${id}`);
  }

  // ---- agenda et tableau de bord
  agendaConfig() {
    return this.http.get<AgendaConfig>('/api/agenda/config');
  }
  dashboard(doctorId?: number | null) {
    return this.http.get<Dashboard>('/api/dashboard', { params: doctorId != null ? { doctorId } : {} });
  }

  // ---- espace patient
  portalDoctors() {
    return this.http.get<Doctor[]>('/api/portal/doctors');
  }
  portalAvailability(doctorId: number, date: string) {
    return this.http.get<string[]>('/api/portal/availability', { params: { doctorId, date } });
  }
  portalAppointments() {
    return this.http.get<PortalAppointment[]>('/api/portal/appointments');
  }
  portalBook(r: PortalBooking) {
    return this.http.post<PortalAppointment>('/api/portal/appointments', r);
  }
  portalCancel(id: number) {
    return this.http.delete<PortalAppointment>(`/api/portal/appointments/${id}`);
  }
}
