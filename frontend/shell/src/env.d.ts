/// <reference types="@rsbuild/core/types" />

declare namespace NodeJS {
  interface ProcessEnv {
    /** URL base del API Gateway, inyectada en tiempo de compilacion. */
    API_URL: string;
  }
}
