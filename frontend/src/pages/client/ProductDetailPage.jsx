import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { ArrowLeft } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { productService } from "../../services/productService";
import VariantPicker from "../../components/VariantPicker";
import ProductReviews from "../../components/ProductReviews";
import SizeChart from "../../components/SizeChart";
import { getApiError } from "../../components/ApiError";
import ErrorAlert from "../../components/admin/ErrorAlert";

const BackLink = () => (
  <Button asChild variant="link" className="mb-4 px-0"><Link to="/products"><ArrowLeft />Danh sách sản phẩm</Link></Button>
);

export default function ProductDetailPage() {
  const { id } = useParams();
  const [product, setProduct] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    productService.getById(id).then(setProduct).catch((e) => setError(getApiError(e)));
  }, [id]);

  if (error) return <><BackLink /><ErrorAlert error={error} /></>;
  if (!product) return <p className="text-muted-foreground">Đang tải...</p>;

  return (
    <>
      <BackLink />
      <div className="grid items-start gap-8 md:grid-cols-[minmax(0,1fr)_22rem]">
        <div className="grid gap-3">
          {product.images.map((img) => (
            <img key={img.id} src={img.imageUrl} alt={product.name} className="w-full rounded-xl border bg-muted" />
          ))}
        </div>
        <div className="grid gap-4 md:sticky md:top-20">
          <div>
            <p className="text-sm text-muted-foreground">{product.brandName} · {product.categoryName}</p>
            <h1 className="text-3xl font-semibold tracking-tight">{product.name}</h1>
          </div>
          {product.description && <p className="text-muted-foreground">{product.description}</p>}
          <Card>
            <CardContent>
              {product.active ? <VariantPicker product={product} /> : <p className="text-muted-foreground">Mẫu giày đã ngừng kinh doanh</p>}
            </CardContent>
          </Card>
          <SizeChart brandId={product.brandId} brandName={product.brandName} />
        </div>
      </div>
      <ProductReviews product={product} />
    </>
  );
}
