import type {MockedObject} from 'vitest';
import {TestBed} from '@angular/core/testing';
import {MatDialogRef} from '@angular/material/dialog';
import {PartialCostContributionDialogComponent} from './partial-cost-contribution-dialog.component';

describe('PartialCostContributionDialogComponent', () => {
  let dialogRef: MockedObject<MatDialogRef<PartialCostContributionDialogComponent>>;

  beforeEach(() => {
    dialogRef = {
      close: vi.fn().mockName('MatDialogRef.close')
    } as any;
    TestBed.configureTestingModule({
      providers: [{provide: MatDialogRef, useValue: dialogRef}]
    }).compileComponents();
  });

  it('confirming closes the dialog with the entered amount', () => {
    const component = TestBed.createComponent(PartialCostContributionDialogComponent).componentInstance;
    component.amountInput.set(3);

    component.confirm();

    expect(dialogRef.close).toHaveBeenCalledWith(3);
  });

  it('confirming without a positive amount keeps the dialog open', () => {
    const component = TestBed.createComponent(PartialCostContributionDialogComponent).componentInstance;

    component.confirm();
    component.amountInput.set(0);
    component.confirm();

    expect(dialogRef.close).not.toHaveBeenCalled();
  });
});
