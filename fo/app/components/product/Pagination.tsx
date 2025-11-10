'use client'

interface PaginationProps {
  currentPage: number
  totalPages: number
  onPageChange: (page: number) => void
}

export default function Pagination({
  currentPage,
  totalPages,
  onPageChange,
}: PaginationProps) {
  if (totalPages <= 1) return null

  const getPageNumbers = () => {
    const pages: (number | string)[] = []
    const maxVisible = 5
    const halfVisible = Math.floor(maxVisible / 2)

    if (totalPages <= maxVisible) {
      // 전체 페이지가 5개 이하면 모두 표시
      for (let i = 0; i < totalPages; i++) {
        pages.push(i)
      }
    } else {
      // 이전 페이지
      if (currentPage > halfVisible) {
        pages.push(0)
        pages.push('...')
      }

      // 현재 페이지 주변
      const startPage = Math.max(0, currentPage - halfVisible)
      const endPage = Math.min(totalPages - 1, currentPage + halfVisible)

      for (let i = startPage; i <= endPage; i++) {
        pages.push(i)
      }

      // 다음 페이지
      if (currentPage < totalPages - 1 - halfVisible) {
        pages.push('...')
        pages.push(totalPages - 1)
      }
    }

    return pages
  }

  const pages = getPageNumbers()

  return (
    <div className="flex justify-center items-center gap-2 my-8">
      {/* 이전 페이지 버튼 */}
      <button
        onClick={() => onPageChange(currentPage - 1)}
        disabled={currentPage === 0}
        className="px-4 py-2 border border-gray-300 rounded-md text-gray-700 hover:bg-gray-100 disabled:opacity-50 disabled:cursor-not-allowed transition-colors"
        aria-label="이전 페이지"
      >
        이전
      </button>

      {/* 페이지 번호 */}
      {pages.map((page, index) =>
        page === '...' ? (
          <span key={`ellipsis-${index}`} className="px-2 py-2 text-gray-500">
            ...
          </span>
        ) : (
          <button
            key={page}
            onClick={() => onPageChange(page as number)}
            className={`px-4 py-2 rounded-md transition-colors ${
              currentPage === page
                ? 'bg-blue-500 text-white font-semibold'
                : 'border border-gray-300 text-gray-700 hover:bg-gray-100'
            }`}
            aria-label={`페이지 ${(page as number) + 1}`}
            aria-current={currentPage === page ? 'page' : undefined}
          >
            {(page as number) + 1}
          </button>
        )
      )}

      {/* 다음 페이지 버튼 */}
      <button
        onClick={() => onPageChange(currentPage + 1)}
        disabled={currentPage === totalPages - 1}
        className="px-4 py-2 border border-gray-300 rounded-md text-gray-700 hover:bg-gray-100 disabled:opacity-50 disabled:cursor-not-allowed transition-colors"
        aria-label="다음 페이지"
      >
        다음
      </button>
    </div>
  )
}
