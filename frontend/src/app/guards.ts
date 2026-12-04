import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Only for connected users. */
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.sessionValide() ? true : inject(Router).createUrlTree(['/login']);
};

/**
 * Only for users holding an authority. This hides screens; it is not security: the server checks
 * the same right on every call.
 */
export const droitGuard =
  (autorite: string): CanActivateFn =>
  () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.sessionValide()) {
      return router.createUrlTree(['/login']);
    }
    return auth.hasAuthority(autorite) ? true : router.createUrlTree(['/acces-refuse']);
  };
