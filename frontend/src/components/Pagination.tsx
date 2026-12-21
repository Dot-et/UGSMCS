import { Button } from "./Button";

interface PaginationProps {
  page: number;
  totalPages: number;
  onPageChange: (page: number) => void;
  totalElements?: number;
}

export function Pagination({ page, totalPages, onPageChange, totalElements }: PaginationProps) {
  if (totalPages <= 1) return null;
  return (
    <div className="pagination">
      <Button size="sm" onClick={() => onPageChange(page - 1)} disabled={page === 0}>Previous</Button>
      <span className="pagination-info">
        Page {page + 1} of {totalPages}
        {totalElements !== undefined && ` (${totalElements} total)`}
      </span>
      <Button size="sm" onClick={() => onPageChange(page + 1)} disabled={page + 1 >= totalPages}>Next</Button>
    </div>
  );
}
