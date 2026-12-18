package com.example.markplace;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(Product product);
    }

    private List<Product> items = new ArrayList<>();
    private final OnItemClickListener listener;

    public ProductAdapter(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<Product> newItems) {
        this.items = new ArrayList<>(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Product product = items.get(position);
        holder.tvTitle.setText(product.getItemName());
        holder.tvPrice.setText(formatIDR(product.getPrice()));
        holder.tvSoldBadge.setVisibility(product.isSold() ? View.VISIBLE : View.GONE);

        holder.itemView.setOnClickListener(v -> {
            Context context = v.getContext();
            Intent intent = new Intent(context, ProductDetailActivity.class);
            intent.putExtra(ProductDetailActivity.EXTRA_PRODUCT_ID, product.getProductId());
            intent.putExtra(ProductDetailActivity.EXTRA_PRODUCT_NAME, product.getItemName());
            intent.putExtra(ProductDetailActivity.EXTRA_PRODUCT_PRICE, (double) product.getPrice());
            intent.putExtra(ProductDetailActivity.EXTRA_SELLER_USERNAME, product.getSellerUsername());
            intent.putExtra(ProductDetailActivity.EXTRA_IS_SOLD, product.isSold());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private String formatIDR(long amount) {
        NumberFormat nf = NumberFormat.getNumberInstance(new Locale("in", "ID"));
        return "IDR " + nf.format(amount);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvPrice, tvSoldBadge;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvProductTitle);
            tvPrice = itemView.findViewById(R.id.tvProductPrice);
            tvSoldBadge = itemView.findViewById(R.id.tvSoldBadge);
        }
    }
}