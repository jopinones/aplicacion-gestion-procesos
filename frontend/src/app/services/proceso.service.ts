import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  AsignarTareaRequest,
  CompletarTareaRequest,
  IniciarProcesoRequest,
  IniciarProcesoResponse,
  MensajeResponse,
  TareasResponse,
} from '../models/proceso.models';

/**
 * Servicio singleton que encapsula todas las llamadas HTTP al backend Spring Boot.
 *
 * PUERTO DEL BACKEND: si se necesita cambiarlo, editar la constante abajo.
 */
@Injectable({ providedIn: 'root' })
export class ProcesoService {
  private readonly http = inject(HttpClient);

  // ── CAMBIAR AQUI EL PUERTO SI EL BACKEND USA OTRO ────────────────────────
  private readonly baseUrl = 'http://localhost:8091/api';
  // ─────────────────────────────────────────────────────────────────────────

  iniciarProceso(request: IniciarProcesoRequest): Observable<IniciarProcesoResponse> {
    return this.http.post<IniciarProcesoResponse>(`${this.baseUrl}/proceso/iniciar`, request);
  }

  listarTareas(): Observable<TareasResponse> {
    return this.http.get<TareasResponse>(`${this.baseUrl}/tareas`);
  }

  asignarTarea(tareaId: string, request: AsignarTareaRequest): Observable<MensajeResponse> {
    return this.http.post<MensajeResponse>(
      `${this.baseUrl}/tareas/${tareaId}/asignar`,
      request,
    );
  }

  completarTarea(tareaId: string, request: CompletarTareaRequest): Observable<MensajeResponse> {
    return this.http.post<MensajeResponse>(
      `${this.baseUrl}/tareas/${tareaId}/completar`,
      request,
    );
  }
}
