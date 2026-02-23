// ─── Request/Response models ────────────────────────────────────────

export interface IniciarProcesoRequest {
  nombre: string;
  edad: number;
}

export interface IniciarProcesoResponse {
  processInstanceKey: string;
  mensaje: string;
}

export interface TareaVariables {
  nombre?: string;
  edad?: number;
  [key: string]: unknown;
}

export interface Tarea {
  tareaId: string;
  nombre: string;
  usuarioAsignado: string | null;
  variables: TareaVariables;
}

export interface TareasResponse {
  tareas: Tarea[];
}

export interface AsignarTareaRequest {
  usuario: string;
}

export interface CompletarTareaRequest {
  variables: Record<string, unknown>;
}

export interface MensajeResponse {
  mensaje: string;
}

export interface ErrorResponse {
  error: string;
  detalle?: Record<string, string>;
}
