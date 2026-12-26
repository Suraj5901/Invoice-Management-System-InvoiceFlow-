import { InrPipe } from './inr.pipe';

describe('InrPipe', () => {
  const pipe = new InrPipe();

  it('formats standard amounts in Indian Rupee locale', () => {
    expect(pipe.transform(1180)).toContain('1,180.00');
    expect(pipe.transform(125000.5)).toContain('1,25,000.50');
  });

  it('handles null, undefined, and invalid inputs gracefully', () => {
    expect(pipe.transform(null)).toContain('0.00');
    expect(pipe.transform(undefined)).toContain('0.00');
    expect(pipe.transform('abc')).toContain('0.00');
  });
});
