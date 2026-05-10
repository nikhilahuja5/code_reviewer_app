import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';

type ReviewResponse = {
  review: string;
};

@Injectable({
  providedIn: 'root'
})
export class CodeReviewService {
  private http = inject(HttpClient);
  private apiUrl = 'http://localhost:8080/api/review';
  constructor() { }

  getReview(code: string, language: string) {
    return this.http.post<ReviewResponse>(this.apiUrl, {
      code,
      language
    });
  }
}
