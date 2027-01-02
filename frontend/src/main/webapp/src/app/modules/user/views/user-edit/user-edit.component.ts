import {afterRenderEffect, Component, inject, input, linkedSignal, viewChild} from '@angular/core';
import {HttpErrorResponse} from '@angular/common/http';
import {Router} from '@angular/router';
import {UserApiService, UserData, UserPermission} from '../../../../api/user-api.service';
import {UserFormComponent} from '../../components/user-form/user-form.component';
import {MatButtonModule} from '@angular/material/button';
import {TafelToastrService} from '../../../../common/components/tafel-toastr/tafel-toastr.service';
import {extractErrorMessage} from '../../../../common/api/problem-detail';
import {SUPPRESS_ERROR_TOAST_CONTEXT} from '../../../../common/http/suppress-error-toast.token';
import {HasUnsavedChanges} from '../../../../common/guards/unsaved-changes.guard';

@Component({
  selector: 'tafel-user-edit',
  templateUrl: 'user-edit.component.html',
  imports: [
    UserFormComponent,
    MatButtonModule
  ],
  // Fills the height the layout gives the screen, so the sticky action bar rests at the bottom
  // of the viewport even while the content is short - same pattern as the customer quick check.
  host: {class: 'flex flex-1 flex-col'}
})
export class UserEditComponent implements HasUnsavedChanges {
  permissionsData = input<UserPermission[]>();
  userData = input<UserData>();

  // Writable signal linked to input - resets when userData changes, locally writable from form updates
  userUpdated = linkedSignal<UserData | undefined>(() => this.userData());
  userFormComponent = viewChild<UserFormComponent>(UserFormComponent);
  private readonly userApiService = inject(UserApiService);
  private readonly router = inject(Router);
  private readonly toastr = inject(TafelToastrService);

  constructor() {
    // Mark forms as touched when userData changes (deferred to next microtask)
    afterRenderEffect(() => {
      const userData = this.userData();
      if (userData) {
        const formComponent = this.userFormComponent();
        if (formComponent) {
          formComponent.markAllAsTouched();
        }
      }
    });
  }

  userDataUpdated(event: UserData) {
    this.userUpdated.set(event);
  }

  save() {
    const formComponent = this.userFormComponent();
    if (formComponent) {
      formComponent.markAllAsTouched();
    }

    const observer = {
      next: (user: UserData) => {
        // Rebase the dirty check on the just-saved state before navigating away, so the
        // unsaved-changes guard that fires on that same navigation doesn't ask to confirm
        // discarding changes that were, in fact, just saved.
        formComponent?.markSaved();
        this.router.navigate(['/benutzer/detail', user.id]);
      },
      error: (error: HttpErrorResponse) => {
        this.toastr.error(extractErrorMessage(error));
      },
    };

    if (!this.userData()) {
      this.userApiService.createUser(this.userUpdated()!, SUPPRESS_ERROR_TOAST_CONTEXT).subscribe(observer);
    } else {
      this.userApiService.updateUser(this.userUpdated()!, SUPPRESS_ERROR_TOAST_CONTEXT).subscribe(observer);
    }
  }

  isSaveEnabled(): boolean {
    const formComponent = this.userFormComponent();
    if (formComponent) {
      return formComponent.isValid();
    }
    return false;
  }

  hasUnsavedChanges(): boolean {
    const formComponent = this.userFormComponent();
    return !!formComponent && formComponent.isDirty();
  }

}
