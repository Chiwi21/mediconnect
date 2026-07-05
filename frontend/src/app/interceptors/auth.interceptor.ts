import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from '../auth/auth.service';

/**
 * Interceptor funcional (estilo moderno de Angular 15+, reemplaza a la
 * clase HttpInterceptor). Se registra en app.config.ts via
 * provideHttpClient(withInterceptors([authInterceptor])).
 *
 * Agrega automaticamente "Authorization: Bearer <token>" a TODA peticion
 * saliente si existe una sesion activa. Las peticiones a /auth/login y
 * /auth/register tambien pasan por aqui sin problema, ya que el Gateway
 * las tiene en la lista blanca (no exige token para esas dos rutas).
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const token = authService.getToken();

  if (token) {
    const clonedRequest = req.clone({
      setHeaders: { Authorization: `Bearer ${token}` }
    });
    return next(clonedRequest);
  }

  return next(req);
};
