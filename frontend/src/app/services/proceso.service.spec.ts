import { TestBed } from '@angular/core/testing';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { ProcesoService } from './proceso.service';

describe('ProcesoService', () => {
  let service: ProcesoService;
  let httpMock: HttpTestingController;
  const base = 'http://localhost:8090/api';

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        ProcesoService,
      ],
    });
    service = TestBed.inject(ProcesoService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('iniciarProceso – POST /api/proceso/iniciar', () => {
    const req = { nombre: 'Juan', edad: 25 };
    const res = { processInstanceKey: '123', mensaje: 'Proceso iniciado exitosamente' };

    service.iniciarProceso(req).subscribe(r => {
      expect(r.processInstanceKey).toBe('123');
    });

    const mock = httpMock.expectOne(`${base}/proceso/iniciar`);
    expect(mock.request.method).toBe('POST');
    expect(mock.request.body).toEqual(req);
    mock.flush(res);
  });

  it('listarTareas – GET /api/tareas', () => {
    const res = { tareas: [{ tareaId: '1', nombre: 'Revisar Solicitud', usuarioAsignado: null, variables: {} }] };

    service.listarTareas().subscribe(r => {
      expect(r.tareas.length).toBe(1);
    });

    const mock = httpMock.expectOne(`${base}/tareas`);
    expect(mock.request.method).toBe('GET');
    mock.flush(res);
  });

  it('asignarTarea – POST /api/tareas/{id}/asignar', () => {
    service.asignarTarea('1', { usuario: 'demo' }).subscribe(r => {
      expect(r.mensaje).toContain('demo');
    });

    const mock = httpMock.expectOne(`${base}/tareas/1/asignar`);
    expect(mock.request.method).toBe('POST');
    mock.flush({ mensaje: 'Tarea asignada exitosamente a demo' });
  });

  it('completarTarea – POST /api/tareas/{id}/completar', () => {
    service.completarTarea('1', { variables: { aprobado: true } }).subscribe(r => {
      expect(r.mensaje).toBe('Tarea completada exitosamente');
    });

    const mock = httpMock.expectOne(`${base}/tareas/1/completar`);
    expect(mock.request.method).toBe('POST');
    mock.flush({ mensaje: 'Tarea completada exitosamente' });
  });
});
