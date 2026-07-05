import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { authInterceptor } from './interceptors/auth.interceptor';
import { unauthorizedInterceptor } from './interceptors/unauthorized.interceptor';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    // Orden importa: authInterceptor agrega el token de salida;
    // unauthorizedInterceptor reacciona a 401 en la respuesta.
    provideHttpClient(withInterceptors([authInterceptor, unauthorizedInterceptor]))
  ]
};
