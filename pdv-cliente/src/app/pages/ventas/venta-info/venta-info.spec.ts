import { ComponentFixture, TestBed } from '@angular/core/testing';

import { VentaInfo } from './venta-info';

describe('VentaInfo', () => {
  let component: VentaInfo;
  let fixture: ComponentFixture<VentaInfo>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [VentaInfo]
    })
    .compileComponents();

    fixture = TestBed.createComponent(VentaInfo);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
