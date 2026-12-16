import {Component, inject, signal} from '@angular/core';
import {MatDialogRef} from '@angular/material/dialog';
import {MatButtonModule} from '@angular/material/button';
import {MatFormFieldModule} from '@angular/material/form-field';
import {MatInputModule} from '@angular/material/input';
import {FormsModule} from '@angular/forms';
import {TafelDialogComponent} from '../../../../common/components/tafel-dialog/tafel-dialog.component';

/**
 * Asks for the amount a household paid when it could only pay part of this distribution's cost
 * contribution. Closes with that amount, or with nothing when cancelled.
 */
@Component({
  selector: 'tafel-partial-cost-contribution-dialog',
  imports: [TafelDialogComponent, MatButtonModule, MatFormFieldModule, MatInputModule, FormsModule],
  templateUrl: 'partial-cost-contribution-dialog.component.html',
})
export class PartialCostContributionDialogComponent {
  readonly dialogRef = inject(MatDialogRef<PartialCostContributionDialogComponent>);
  amountInput = signal<number | null>(null);

  confirm() {
    const amount = this.amountInput();
    if (amount && amount > 0) {
      this.dialogRef.close(amount);
    }
  }
}
