import type { ReactNode } from "react";
import { useRouterState } from "@tanstack/react-router";

const PAGE_DESCRIPTIONS: Record<string, string> = {
  "/": "Theo dõi hàng hóa, phát hiện tồn kho thấp và tiếp tục công việc trong kho.",
  "/products": "Quản lý danh mục, tra cứu theo mã hoặc tìm sản phẩm trong khoảng giá.",
  "/transactions": "Ghi nhận nhập, xuất hàng và theo dõi từng thay đổi tồn kho.",
  "/alerts": "Xác định sản phẩm cần nhập bổ sung theo số tồn và ngưỡng cảnh báo.",
  "/reports": "Theo dõi doanh thu từ phiếu xuất có hiệu lực và giá trị hàng còn trong kho.",
  "/visualizer": "Quan sát dữ liệu và giải thích cách bốn cấu trúc xử lý từng thao tác.",
  "/performance": "Đo thời gian thực thi trên Java và đối chiếu với độ phức tạp thuật toán.",
  "/system": "Kiểm tra kết nối, tính nhất quán dữ liệu và chạy demo theo thành viên.",
};

export function PageHeader({
  title,
  actions,
  description,
}: {
  title: string;
  actions?: ReactNode;
  description?: string;
}) {
  const pathname = useRouterState({ select: (state) => state.location.pathname });
  return (
    <header className="flex flex-col gap-4 border-b border-border pb-5 xl:flex-row xl:items-center xl:justify-between">
      <div className="min-w-0">
        <h1 className="text-2xl leading-tight font-semibold text-foreground sm:text-[28px]">
          {title}
        </h1>
        <p className="mt-1.5 max-w-2xl text-sm leading-relaxed text-muted-foreground">
          {description ?? PAGE_DESCRIPTIONS[pathname]}
        </p>
      </div>
      {actions ? (
        <div className="flex w-full flex-wrap items-center gap-2 sm:w-auto sm:shrink-0 sm:justify-end">
          {actions}
        </div>
      ) : null}
    </header>
  );
}
