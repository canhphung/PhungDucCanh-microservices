/** Icon Font Awesome (solid), chỉ để trang trí nên ẩn khỏi trình đọc màn hình. */
export default function Icon({ name }) {
  return <i className={`fa-solid fa-${name}`} aria-hidden="true" />;
}
