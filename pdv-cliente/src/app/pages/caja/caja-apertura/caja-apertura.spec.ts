import { ComponentFixture, TestBed } from '@angular/core/testing';

import { CajaApertura } from './caja-apertura';

describe('CajaApertura', () => {
  let component: CajaApertura;
  let fixture: ComponentFixture<CajaApertura>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CajaApertura]
    })
    .compileComponents();

    fixture = TestBed.createComponent(CajaApertura);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
