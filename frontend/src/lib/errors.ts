import { ApiError } from './api'

/** Field name -> message from a backend validation error, or {} for any other error. */
export function fieldErrorsOf(error: unknown): Record<string, string> {
  return error instanceof ApiError ? error.fieldErrors : {}
}
