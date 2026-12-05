/** Tiêu đề trang quản trị: nhóm (overline) + tên trang + mô tả ngắn + nút hành động. */
export default function PageHeader({ group, title, description, children }) {
  return (
    <div className="page-head">
      <div>
        {group && <p className="overline">{group}</p>}
        <h1>{title}</h1>
        {description && <p className="page-desc">{description}</p>}
      </div>
      {children && <div className="actions">{children}</div>}
    </div>
  );
}
