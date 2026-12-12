import { Link } from "react-router-dom";
import { Card, CardContent } from "@/components/ui/card";
import VariantPicker from "./VariantPicker";

/** 1 mẫu giày trong danh sách: ảnh, tên (link sang chi tiết), chọn biến thể và thêm vào giỏ. */
export default function ProductCard({ product }) {
  const image = product.images[0]?.imageUrl;

  return (
    <Card className="gap-0 pt-0">
      <Link to={`/products/${product.id}`} tabIndex={-1} aria-hidden="true">
        {image
          ? <img src={image} alt="" className="aspect-[3/2] w-full bg-muted object-cover" />
          : <div className="aspect-[3/2] w-full bg-muted" />}
      </Link>
      <CardContent className="grid gap-3 pt-4">
        <div>
          <p className="text-xs text-muted-foreground">{product.brandName} · {product.categoryName}</p>
          <h3 className="font-semibold leading-snug">
            <Link to={`/products/${product.id}`} className="hover:underline">{product.name}</Link>
          </h3>
        </div>
        <VariantPicker product={product} />
      </CardContent>
    </Card>
  );
}
