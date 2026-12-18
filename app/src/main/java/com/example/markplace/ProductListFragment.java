package com.example.markplace;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ProductListFragment extends Fragment {

    private static final String ARG_IS_MY_LISTINGS = "is_my_listings";
    private static final int PAGE_SIZE = 4;

    private boolean isMyListings;
    private int currentPage = 1;
    private String currentQuery = "";

    private final List<Product> sourceProducts = new ArrayList<>();
    private final List<Product> filteredProducts = new ArrayList<>();

    private ProductAdapter adapter;
    private RecyclerView rvProducts;
    private TextView tvEmpty, tvPageInfo;
    private Button btnPrevPage, btnNextPage;

    public static ProductListFragment newInstance(boolean isMyListings) {
        ProductListFragment fragment = new ProductListFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_IS_MY_LISTINGS, isMyListings);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_product_list, container, false);

        if (getArguments() != null) {
            isMyListings = getArguments().getBoolean(ARG_IS_MY_LISTINGS, false);
        }

        EditText etSearch = view.findViewById(R.id.etSearch);
        rvProducts = view.findViewById(R.id.rvProducts);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        tvPageInfo = view.findViewById(R.id.tvPageInfo);
        btnPrevPage = view.findViewById(R.id.btnPrevPage);
        btnNextPage = view.findViewById(R.id.btnNextPage);

        etSearch.setHint(isMyListings ? "Search in My Listings..." : "Search items in Marketplace...");

        adapter = new ProductAdapter(product -> {
            // TODO: Pindah ke ProductDetailActivity sambil mengirim productId
            Toast.makeText(requireContext(),
                    "Membuka detail: " + product.getItemName(), Toast.LENGTH_SHORT).show();
        });

        rvProducts.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        rvProducts.setAdapter(adapter);

        loadDummyData();
        applyFilterAndRender();

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s.toString().trim().toLowerCase();
                currentPage = 1;
                applyFilterAndRender();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        btnPrevPage.setOnClickListener(v -> {
            if (currentPage > 1) {
                currentPage--;
                renderPage();
            }
        });

        btnNextPage.setOnClickListener(v -> {
            int totalPages = getTotalPages();
            if (currentPage < totalPages) {
                currentPage++;
                renderPage();
            }
        });

        return view;
    }

    private void loadDummyData() {
        sourceProducts.clear();
        if (isMyListings) {
            sourceProducts.add(new Product(1, "MacBook Air M1 2020 8/256GB Space Gray", 9500000, false, "mark_binus"));
            sourceProducts.add(new Product(2, "Buku Algoritma dan Pemrograman C#", 120000, true, "mark_binus"));
            sourceProducts.add(new Product(3, "Keychron K2 Mechanical Keyboard", 850000, false, "mark_binus"));
            sourceProducts.add(new Product(4, "Monitor LG 24 Inch IPS Full HD", 1450000, false, "mark_binus"));
            sourceProducts.add(new Product(5, "Tas Ransel Laptop Anti Air", 180000, false, "mark_binus"));
        } else {
            sourceProducts.add(new Product(101, "Logitech MX Master 3S Wireless Mouse", 1150000, false, "siti_aminah"));
            sourceProducts.add(new Product(102, "iPad Gen 9 64GB WiFi Only Mulus", 3800000, false, "budi_binus"));
            sourceProducts.add(new Product(103, "Sony WH-1000XM4 Noise Cancelling", 2900000, false, "siti_aminah"));
            sourceProducts.add(new Product(104, "Meja Belajar Minimalis Kayu", 450000, false, "andi_binus"));
            sourceProducts.add(new Product(105, "Kalkulator Ilmiah Casio FX-991EX", 260000, false, "budi_binus"));
            sourceProducts.add(new Product(106, "Standing Desk Converter", 750000, false, "siti_aminah"));
        }
    }

    private void applyFilterAndRender() {
        filteredProducts.clear();
        for (Product p : sourceProducts) {
            // Produk SOLD tidak tampil di katalog Marketplace publik
            if (!isMyListings && p.isSold()) continue;

            if (currentQuery.isEmpty() || p.getItemName().toLowerCase().contains(currentQuery)) {
                filteredProducts.add(p);
            }
        }
        renderPage();
    }

    private void renderPage() {
        int totalItems = filteredProducts.size();
        if (totalItems == 0) {
            rvProducts.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);
            tvPageInfo.setText("Page 0 / 0");
            btnPrevPage.setEnabled(false);
            btnNextPage.setEnabled(false);
            return;
        }

        rvProducts.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);

        int totalPages = getTotalPages();
        if (currentPage > totalPages) currentPage = totalPages;

        int start = (currentPage - 1) * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, totalItems);

        adapter.setItems(filteredProducts.subList(start, end));
        tvPageInfo.setText("Page " + currentPage + " / " + totalPages);
        btnPrevPage.setEnabled(currentPage > 1);
        btnNextPage.setEnabled(currentPage < totalPages);
    }

    private int getTotalPages() {
        return Math.max(1, (int) Math.ceil((double) filteredProducts.size() / PAGE_SIZE));
    }
}