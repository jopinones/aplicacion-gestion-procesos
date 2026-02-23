import { ComponentFixture, TestBed, fakeAsync, tick } from '@angular/core/testing';
import { BandejaComponent } from './bandeja.component';
import { ProcesoService } from '../../services/proceso.service';
import { provideAnimations } from '@angular/platform-browser/animations';
import { of, throwError } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';
import { By } from '@angular/platform-browser';

describe('BandejaComponent', () => {
  let component: BandejaComponent;
  let fixture: ComponentFixture<BandejaComponent>;
  let mockService: jasmine.SpyObj<ProcesoService>;

  const mockTareas = {
    tareas: [
      {
        tareaId: '111',
        nombre: 'Revisar Solicitud',
        usuarioAsignado: null,
        variables: { nombre: 'Ana García', edad: 25 },
      },
    ],
  };

  beforeEach(async () => {
    mockService = jasmine.createSpyObj('ProcesoService', [
      'iniciarProceso',
      'listarTareas',
      'asignarTarea',
      'completarTarea',
    ]);

    // Default: listarTareas returns empty
    mockService.listarTareas.and.returnValue(of({ tareas: [] }));

    await TestBed.configureTestingModule({
      imports: [BandejaComponent],
      providers: [
        { provide: ProcesoService, useValue: mockService },
        provideAnimations(),
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(BandejaComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('crea el componente correctamente', () => {
    expect(component).toBeTruthy();
  });

  it('carga las tareas al iniciar', () => {
    expect(mockService.listarTareas).toHaveBeenCalledTimes(1);
  });

  it('muestra el formulario con campo Nombre y Edad', () => {
    const nombreInput = fixture.debugElement.query(
      By.css('input[formControlName="nombre"]'));
    const edadInput = fixture.debugElement.query(
      By.css('input[formControlName="edad"]'));
    expect(nombreInput).toBeTruthy();
    expect(edadInput).toBeTruthy();
  });

  it('botón "Iniciar Proceso" deshabilitado con formulario inválido', () => {
    const btn = fixture.debugElement.query(By.css('button[type="submit"]'));
    expect(btn.nativeElement.disabled).toBeTrue();
  });

  it('botón "Iniciar Proceso" habilitado con formulario válido', () => {
    component.form.setValue({ nombre: 'Ana', edad: 30 });
    fixture.detectChanges();
    const btn = fixture.debugElement.query(By.css('button[type="submit"]'));
    expect(btn.nativeElement.disabled).toBeFalse();
  });

  it('onIniciarProceso – llama al servicio con los valores correctos', fakeAsync(() => {
    mockService.iniciarProceso.and.returnValue(
      of({ processInstanceKey: '999', mensaje: 'Proceso iniciado exitosamente' }));
    mockService.listarTareas.and.returnValue(of({ tareas: [] }));

    component.form.setValue({ nombre: 'Carlos', edad: 20 });
    component.onIniciarProceso();
    tick(1500);
    fixture.detectChanges();

    expect(mockService.iniciarProceso).toHaveBeenCalledWith({ nombre: 'Carlos', edad: 20 });
  }));

  it('muestra tareas en la tabla', () => {
    component.tareas.set(mockTareas.tareas);
    fixture.detectChanges();

    const rows = fixture.debugElement.queryAll(By.css('tr[mat-row]'));
    expect(rows.length).toBe(1);
  });

  it('muestra botón Asignar para tarea sin usuario', () => {
    component.tareas.set(mockTareas.tareas);
    fixture.detectChanges();
    const asignarBtn = fixture.debugElement.query(By.css('button[aria-label*="Asignar tarea"]'));
    expect(asignarBtn).toBeTruthy();
  });

  it('no muestra botón Completar para tarea sin usuario', () => {
    component.tareas.set(mockTareas.tareas);
    fixture.detectChanges();
    const completarBtn = fixture.debugElement.query(By.css('button[aria-label*="Completar tarea"]'));
    expect(completarBtn).toBeNull();
  });

  it('muestra botón Completar para tarea con usuario asignado', () => {
    component.tareas.set([{ ...mockTareas.tareas[0], usuarioAsignado: 'demo' }]);
    fixture.detectChanges();
    const completarBtn = fixture.debugElement.query(By.css('button[aria-label*="Completar tarea"]'));
    expect(completarBtn).toBeTruthy();
  });

  it('onAsignar – llama asignarTarea y luego cargarTareas', () => {
    mockService.asignarTarea.and.returnValue(of({ mensaje: 'Tarea asignada exitosamente a demo' }));
    mockService.listarTareas.and.returnValue(of({ tareas: [] }));

    component.onAsignar(mockTareas.tareas[0]);

    expect(mockService.asignarTarea).toHaveBeenCalledWith('111', { usuario: 'demo' });
    expect(mockService.listarTareas).toHaveBeenCalled();
  });

  it('onCompletar – llama completarTarea y luego cargarTareas', () => {
    const tareaAsignada = { ...mockTareas.tareas[0], usuarioAsignado: 'demo' };
    mockService.completarTarea.and.returnValue(of({ mensaje: 'Tarea completada exitosamente' }));
    mockService.listarTareas.and.returnValue(of({ tareas: [] }));

    component.onCompletar(tareaAsignada);

    expect(mockService.completarTarea).toHaveBeenCalledWith('111', { variables: {} });
    expect(mockService.listarTareas).toHaveBeenCalled();
  });

  it('tareaCount – devuelve texto correcto según cantidad', () => {
    component.tareas.set([]);
    expect(component.tareaCount()).toBe('Sin tareas activas');

    component.tareas.set([mockTareas.tareas[0]]);
    expect(component.tareaCount()).toBe('1 tarea activa');

    component.tareas.set([mockTareas.tareas[0], { ...mockTareas.tareas[0], tareaId: '222' }]);
    expect(component.tareaCount()).toBe('2 tareas activas');
  });

  it('maneja error HTTP en listarTareas sin romper la UI', () => {
    mockService.listarTareas.and.returnValue(
      throwError(() => new HttpErrorResponse({ status: 503, statusText: 'Service Unavailable' }))
    );
    expect(() => component.cargarTareas()).not.toThrow();
  });
});
