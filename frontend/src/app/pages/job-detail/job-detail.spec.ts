import { MAX_CV_BYTES, cvProblem } from './job-detail';

describe('cvProblem', () => {
  const pdf = (size: number, name = 'cv.pdf', type = 'application/pdf') =>
    new File([new Uint8Array(size)], name, { type });

  it('asks for a file when there is none', () => {
    expect(cvProblem(null)).toBe('apply.chooseFile');
  });

  it('accepts a PDF up to 5 MB', () => {
    expect(cvProblem(pdf(1024))).toBeNull();
    expect(cvProblem(pdf(MAX_CV_BYTES))).toBeNull();
    expect(cvProblem(pdf(10, 'CV.PDF', ''))).toBeNull();
  });

  it('rejects other files and files over 5 MB', () => {
    expect(cvProblem(pdf(10, 'cv.docx', 'application/msword'))).toBe('apply.notPdf');
    expect(cvProblem(pdf(MAX_CV_BYTES + 1))).toBe('apply.tooLarge');
  });
});
