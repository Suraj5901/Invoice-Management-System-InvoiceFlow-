import { Injectable } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  constructor(private snackBar: MatSnackBar) {}

  success(message: string): void {
    this.snackBar.open(message, 'Close', {
      duration: 3200,
      panelClass: ['snackbar-success'],
      horizontalPosition: 'end',
      verticalPosition: 'top'
    });
  }

  error(message: string): void {
    this.snackBar.open(message, 'Dismiss', {
      duration: 5000,
      panelClass: ['snackbar-error'],
      horizontalPosition: 'end',
      verticalPosition: 'top'
    });
  }

  extractError(err: any, fallback = 'Something went wrong. Please try again.'): string {
    if (err?.error?.fieldErrors) {
      const msgs = Object.values(err.error.fieldErrors) as string[];
      if (msgs.length > 0) return msgs[0];
    }
    return err?.error?.message || fallback;
  }
}
