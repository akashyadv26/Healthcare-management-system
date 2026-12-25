export default function Spinner({ size = 'md', className = '' }) {
  const dims =
    size === 'sm' ? 'h-4 w-4 border-2' : size === 'lg' ? 'h-8 w-8 border-[3px]' : 'h-5 w-5 border-2';
  return (
    <span
      role="status"
      aria-label="Loading"
      className={`inline-block animate-spin rounded-full border-slate-200 border-t-brand-700 ${dims} ${className}`}
    />
  );
}
