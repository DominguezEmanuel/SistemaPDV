import { ComponentFixture, TestBed } from '@angular/core/testing';

import { CajaCierre } from './caja-cierre';

describe('CajaCierre', () => {
  let component: CajaCierre;
  let fixture: ComponentFixture<CajaCierre>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CajaCierre]
    })
    .compileComponents();

    fixture = TestBed.createComponent(CajaCierre);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
