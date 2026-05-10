import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';

import { CodeReviewService } from './code-review.service';

describe('CodeReviewService', () => {
  let service: CodeReviewService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient()]
    });
    service = TestBed.inject(CodeReviewService);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
