export type Role = 'DOCTOR' | 'SECRETARY' | 'PATIENT';
export type Status = 'PENDING' | 'CONFIRMED' | 'CANCELLED' | 'DONE';

export const STATUS_LABELS: Record<Status, string> = {
  PENDING: 'À confirmer',
  CONFIRMED: 'Confirmé',
  DONE: 'Terminé',
  CANCELLED: 'Annulé'
};

export interface LoginResponse { token: string; fullName: string; role: Role; doctorId: number | null; }

export interface RegisterRequest {
  firstName: string;
  lastName: string;
  phone: string;
  email: string;
  password: string;
}

export interface Patient {
  id?: number;
  firstName: string;
  lastName: string;
  phone: string;
  email?: string | null;
  birthDate?: string | null;
  address?: string | null;
  notes?: string | null;
}

export interface Doctor {
  id?: number;
  fullName: string;
  specialty?: string | null;
  active: boolean;
  accountEmail?: string | null;
  accountPassword?: string | null;
}

export interface TimeOff {
  id: number;
  doctorId: number;
  doctorName: string;
  startDate: string;
  endDate: string;
  reason?: string | null;
}

export interface TimeOffRequest {
  doctorId: number;
  startDate: string;
  endDate: string;
  reason?: string | null;
}

export interface Appointment {
  id: number;
  patientId: number;
  patientName: string;
  doctorId: number;
  doctorName: string;
  startTime: string;
  endTime: string;
  status: Status;
  reason?: string | null;
  notes?: string | null;
  reminderSentAt?: string | null;
}

export interface AppointmentRequest {
  patientId: number;
  doctorId: number;
  startTime: string;
  durationMinutes?: number;
  reason?: string | null;
  notes?: string | null;
  status?: Status;
}

export interface PortalAppointment {
  id: number;
  doctorName: string;
  startTime: string;
  endTime: string;
  status: Status;
  reason?: string | null;
  cancellable: boolean;
}

export interface PortalBooking { doctorId: number; startTime: string; reason?: string | null; }

export interface AgendaConfig {
  startHour: number;
  endHour: number;
  slotMinutes: number;
  workingDays: string[];
}

export interface Dashboard {
  todayAppointments: number;
  weekAppointments: number;
  pending: number;
  totalPatients: number;
  upcoming: Appointment[];
}
