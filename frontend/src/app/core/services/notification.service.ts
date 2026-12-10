import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { ApiResponse, NotificationItem, PagedResponse } from '../models/claims.models';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  constructor(private readonly http: HttpClient) {}

  getNotifications(page = 0, size = 10): Observable<PagedResponse<NotificationItem>> {
    return this.http
      .get<ApiResponse<PagedResponse<NotificationItem>>>('/api/notifications', {
        params: { page, size },
      })
      .pipe(map((res) => res.data));
  }

  getUnreadCount(): Observable<number> {
    return this.http
      .get<ApiResponse<{ unreadCount: number }>>('/api/notifications/unread-count')
      .pipe(map((res) => res.data.unreadCount));
  }

  markAsRead(id: string): Observable<NotificationItem> {
    return this.http
      .put<ApiResponse<NotificationItem>>(`/api/notifications/${id}/read`, {})
      .pipe(map((res) => res.data));
  }
}
