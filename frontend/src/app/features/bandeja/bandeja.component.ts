import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  OnInit,
  signal,
} from '@angular/core';
import {
  FormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { finalize } from 'rxjs/operators';

// Angular Material
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { MatTableModule } from '@angular/material/table';
import { MatTooltipModule } from '@angular/material/tooltip';

// Services & models
import { ProcesoService } from '../../services/proceso.service';
import { Tarea } from '../../models/proceso.models';

/**
 * Componente principal que integra:
 *  1. Formulario para iniciar el proceso de evaluación.
 *  2. Bandeja de tareas activas con acciones Asignar / Completar.
 */
@Component({
  selector: 'app-bandeja',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatProgressBarModule,
    MatSnackBarModule,
    MatTableModule,
    MatTooltipModule,
  ],
  template: `
    <!-- ─── PROGRESS BAR global ──────────────────────────────────── -->
    @if (loading()) {
      <mat-progress-bar
        class="loading-bar"
        mode="indeterminate"
        aria-label="Cargando, por favor espere"
      />
    }

    <div class="page-container">

      <!-- ════════════════════════════════════════════════════════════
           Sección 1 – Iniciar Proceso
      ════════════════════════════════════════════════════════════════ -->
      <mat-card class="section-card" aria-label="Iniciar proceso de evaluación">
        <mat-card-header>
          <mat-card-title>
            <mat-icon aria-hidden="true">play_circle</mat-icon>
            Iniciar Proceso de Evaluación
          </mat-card-title>
        </mat-card-header>

        <mat-card-content>
          <form
            [formGroup]="form"
            (ngSubmit)="onIniciarProceso()"
            aria-label="Formulario de inicio de proceso"
          >
            <div style="display:flex; gap:16px; flex-wrap:wrap; margin-top:12px;">

              <!-- Nombre -->
              <mat-form-field appearance="outline" style="flex:1; min-width:200px;">
                <mat-label>Nombre</mat-label>
                <input
                  matInput
                  formControlName="nombre"
                  placeholder="Ej.: Juan Pérez"
                  autocomplete="off"
                  aria-required="true"
                />
                @if (form.get('nombre')?.hasError('required') && form.get('nombre')?.touched) {
                  <mat-error role="alert">El nombre es obligatorio</mat-error>
                }
              </mat-form-field>

              <!-- Edad -->
              <mat-form-field appearance="outline" style="width:160px;">
                <mat-label>Edad</mat-label>
                <input
                  matInput
                  type="number"
                  formControlName="edad"
                  placeholder="Ej.: 25"
                  min="1"
                  max="120"
                  aria-required="true"
                />
                @if (form.get('edad')?.hasError('required') && form.get('edad')?.touched) {
                  <mat-error role="alert">La edad es obligatoria</mat-error>
                }
                @if (form.get('edad')?.hasError('min') || form.get('edad')?.hasError('max')) {
                  <mat-error role="alert">La edad debe estar entre 1 y 120</mat-error>
                }
              </mat-form-field>

            </div>

            <mat-card-actions align="end">
              <button
                mat-raised-button
                color="primary"
                type="submit"
                [disabled]="form.invalid || loading()"
                aria-label="Iniciar proceso de evaluación"
              >
                <mat-icon aria-hidden="true">send</mat-icon>
                Iniciar Proceso
              </button>
            </mat-card-actions>
          </form>
        </mat-card-content>
      </mat-card>

      <!-- ════════════════════════════════════════════════════════════
           Sección 2 – Bandeja de Tareas
      ════════════════════════════════════════════════════════════════ -->
      <mat-card class="section-card" aria-label="Bandeja de tareas activas">
        <mat-card-header>
          <mat-card-title>
            <mat-icon aria-hidden="true">inbox</mat-icon>
            Bandeja de Tareas
          </mat-card-title>
          <div style="margin-left:auto;">
            <button
              mat-stroked-button
              color="primary"
              (click)="cargarTareas()"
              [disabled]="loading()"
              aria-label="Actualizar lista de tareas"
            >
              <mat-icon aria-hidden="true">refresh</mat-icon>
              Actualizar
            </button>
          </div>
        </mat-card-header>

        <mat-card-content>
          <!-- Tabla de tareas -->
          <div style="overflow-x:auto;">
            <table
              mat-table
              [dataSource]="tareas()"
              style="width:100%;"
              aria-label="Lista de tareas activas del proceso de evaluación"
            >

              <!-- Columna: Nombre de la tarea -->
              <ng-container matColumnDef="nombre">
                <th mat-header-cell *matHeaderCellDef scope="col">Tarea</th>
                <td mat-cell *matCellDef="let t">{{ t.nombre }}</td>
              </ng-container>

              <!-- Columna: Nombre del solicitante -->
              <ng-container matColumnDef="solicitante">
                <th mat-header-cell *matHeaderCellDef scope="col">Solicitante</th>
                <td mat-cell *matCellDef="let t">{{ t.variables?.nombre ?? '—' }}</td>
              </ng-container>

              <!-- Columna: Edad -->
              <ng-container matColumnDef="edad">
                <th mat-header-cell *matHeaderCellDef scope="col">Edad</th>
                <td mat-cell *matCellDef="let t">{{ t.variables?.edad ?? '—' }}</td>
              </ng-container>

              <!-- Columna: Usuario asignado -->
              <ng-container matColumnDef="usuarioAsignado">
                <th mat-header-cell *matHeaderCellDef scope="col">Asignado a</th>
                <td mat-cell *matCellDef="let t">
                  @if (t.usuarioAsignado) {
                    <span style="color:#1976d2; font-weight:500;">{{ t.usuarioAsignado }}</span>
                  } @else {
                    <span style="color:#999; font-style:italic;">Sin asignar</span>
                  }
                </td>
              </ng-container>

              <!-- Columna: Acciones -->
              <ng-container matColumnDef="acciones">
                <th mat-header-cell *matHeaderCellDef scope="col">Acciones</th>
                <td mat-cell *matCellDef="let t">
                  <div class="actions-cell">
                    @if (!t.usuarioAsignado) {
                      <button
                        mat-flat-button
                        color="accent"
                        (click)="onAsignar(t)"
                        [disabled]="loading()"
                        [attr.aria-label]="'Asignar tarea ' + t.nombre + ' al usuario demo'"
                        matTooltip="Asignar al usuario demo"
                      >
                        <mat-icon aria-hidden="true">person_add</mat-icon>
                        Asignar
                      </button>
                    }
                    @if (t.usuarioAsignado) {
                      <button
                        mat-flat-button
                        color="primary"
                        (click)="onCompletar(t)"
                        [disabled]="loading()"
                        [attr.aria-label]="'Completar tarea ' + t.nombre"
                        matTooltip="Completar tarea y avanzar el proceso"
                      >
                        <mat-icon aria-hidden="true">check_circle</mat-icon>
                        Completar
                      </button>
                    }
                  </div>
                </td>
              </ng-container>

              <tr mat-header-row *matHeaderRowDef="columnas"></tr>
              <tr mat-row *matRowDef="let row; columns: columnas;"></tr>

              <!-- Fila vacía -->
              <tr class="mat-row" *matNoDataRow>
                <td
                  colspan="5"
                  style="text-align:center; padding:24px; color:#777;"
                  role="cell"
                >
                  <mat-icon aria-hidden="true">inbox</mat-icon>
                  <br />
                  No hay tareas activas. Inicia un proceso para verlas aquí.
                </td>
              </tr>
            </table>
          </div>

          <!-- Contador -->
          <p style="margin-top:8px; color:#777; font-size:0.85em;" aria-live="polite">
            {{ tareaCount() }}
          </p>
        </mat-card-content>
      </mat-card>

    </div>
  `,
})
export class BandejaComponent implements OnInit {
  // ── Dependencias ────────────────────────────────────────────────────────────
  private readonly svc  = inject(ProcesoService);
  private readonly fb   = inject(FormBuilder);
  private readonly snack = inject(MatSnackBar);

  // ── Estado reactivo ─────────────────────────────────────────────────────────
  readonly loading = signal(false);
  readonly tareas  = signal<Tarea[]>([]);

  readonly tareaCount = computed(() => {
    const n = this.tareas().length;
    return n === 0
      ? 'Sin tareas activas'
      : n === 1
      ? '1 tarea activa'
      : `${n} tareas activas`;
  });

  // ── Formulario reactivo ─────────────────────────────────────────────────────
  readonly form = this.fb.group({
    nombre: ['', [Validators.required, Validators.minLength(1)]],
    edad:   [null as number | null, [Validators.required, Validators.min(1), Validators.max(120)]],
  });

  // ── Columnas de la tabla ────────────────────────────────────────────────────
  readonly columnas = ['nombre', 'solicitante', 'edad', 'usuarioAsignado', 'acciones'];

  // ── Lifecycle ───────────────────────────────────────────────────────────────
  ngOnInit(): void {
    this.cargarTareas();
  }

  // ── Acciones ────────────────────────────────────────────────────────────────

  /** Inicia el proceso BPMN con los datos del formulario. */
  onIniciarProceso(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }

    const { nombre, edad } = this.form.getRawValue();
    this.loading.set(true);

    this.svc.iniciarProceso({ nombre: nombre!, edad: edad! })
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (res) => {
          this.snack.open(
            `✅ ${res.mensaje} (ID: ${res.processInstanceKey})`,
            'Cerrar',
            { duration: 5000, panelClass: 'snack-success' }
          );
          this.form.reset();
          // Breve delay para que Zeebe cree la tarea antes de recargar
          setTimeout(() => this.cargarTareas(), 1500);
        },
        error: (err: HttpErrorResponse) => {
          this.snack.open(
            `❌ Error al iniciar proceso: ${this.extractError(err)}`,
            'Cerrar',
            { duration: 7000, panelClass: 'snack-error' }
          );
        },
      });
  }

  /** Carga las tareas activas desde el backend. */
  cargarTareas(): void {
    this.loading.set(true);
    this.svc.listarTareas()
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (res) => this.tareas.set(res.tareas ?? []),
        error: (err: HttpErrorResponse) => {
          this.snack.open(
            `⚠️ Error al cargar tareas: ${this.extractError(err)}`,
            'Cerrar',
            { duration: 5000 }
          );
        },
      });
  }

  /** Asigna la tarea al usuario "demo". */
  onAsignar(tarea: Tarea): void {
    this.loading.set(true);
    this.svc.asignarTarea(tarea.tareaId, { usuario: 'demo' })
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (res) => {
          this.snack.open(`✅ ${res.mensaje}`, 'Cerrar', { duration: 4000 });
          this.cargarTareas();
        },
        error: (err: HttpErrorResponse) => {
          this.snack.open(
            `❌ Error al asignar: ${this.extractError(err)}`,
            'Cerrar',
            { duration: 5000 }
          );
        },
      });
  }

  /** Completa la tarea y avanza el proceso (el Gateway evaluará la edad). */
  onCompletar(tarea: Tarea): void {
    this.loading.set(true);
    this.svc.completarTarea(tarea.tareaId, { variables: {} })
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (res) => {
          const edad = tarea.variables?.edad;
          const estado = (typeof edad === 'number' && edad >= 18) ? 'APROBADO' : 'RECHAZADO';
          this.snack.open(
            `✅ ${res.mensaje} → Estado: ${estado}`,
            'Cerrar',
            { duration: 5000 }
          );
          this.cargarTareas();
        },
        error: (err: HttpErrorResponse) => {
          this.snack.open(
            `❌ Error al completar: ${this.extractError(err)}`,
            'Cerrar',
            { duration: 5000 }
          );
        },
      });
  }

  // ── Helpers ─────────────────────────────────────────────────────────────────

  private extractError(err: HttpErrorResponse): string {
    const body = err.error as { error?: string; mensaje?: string } | undefined;
    return body?.error ?? body?.mensaje ?? err.message ?? 'Error desconocido';
  }
}
