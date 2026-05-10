import { Component, inject, signal } from '@angular/core';
import { CodeReviewService } from './code-review.service';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
@Component({
  selector: 'app-root',
  imports: [FormsModule ,CommonModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss'
})
export class AppComponent {
  sourceCode = signal<string>('');
  reviewResult = signal<string>('');
  isAnalyzing = signal<boolean>(false);
  selectedLanguage = signal<string>('c++');

  languages = [
    { name: 'Java', value: 'java' },
    { name: 'Python', value: 'python' },
    { name: 'C++', value: 'c++' },
    { name: 'TypeScript', value: 'typescript' }
  ];
  readonly #codeReviewService = inject(CodeReviewService);

  onReviewSubmit() {
    if (!this.sourceCode().trim()) {
      this.reviewResult.set('Please paste some code before submitting.');
      return;
    }

    this.isAnalyzing.set(true);
    this.reviewResult.set('');

    this.#codeReviewService.getReview(this.sourceCode(), this.selectedLanguage())
    .subscribe({
      next: (data) => {
        this.reviewResult.set(data.review);
        this.isAnalyzing.set(false);
      },
      error: () => {
        this.reviewResult.set('Error connecting to the backend service.');
        this.isAnalyzing.set(false);
      }
    });
  }
}
